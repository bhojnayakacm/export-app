package com.exportapp.api.ledger;

import com.exportapp.api.common.error.InvalidStateException;
import com.exportapp.api.config.AppProperties;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Appends to the immutable LC ledger. Balance snapshots require strictly
 * serial appends per partner, so every write first takes a transaction-scoped
 * PostgreSQL advisory lock keyed by partner id — concurrent writes for the
 * same partner queue up instead of racing the running balance.
 */
@Service
public class LcLedgerService {

	/** Advisory-lock namespace for LC ledger appends (arbitrary, must stay stable). */
	private static final int LEDGER_LOCK_NAMESPACE = 4201;

	private static final BigDecimal ONE_HUNDRED = new BigDecimal(100);

	private final LcLedgerRepository ledgerRepository;
	private final EntityManager entityManager;
	private final BigDecimal marginRatePercent;

	LcLedgerService(LcLedgerRepository ledgerRepository, EntityManager entityManager,
			AppProperties properties) {
		this.ledgerRepository = ledgerRepository;
		this.entityManager = entityManager;
		this.marginRatePercent = properties.orders().partnerMarginRatePercent();
	}

	/**
	 * Records the partner's margin for a freshly placed order as a
	 * MARGIN_CREDIT posting. MANDATORY propagation: this must commit or roll
	 * back atomically with the order that caused it.
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public LcLedgerEntry recordOrderMargin(long deliveryPartnerId, long orderId, UUID orderPublicId,
			long orderTotalCents, String currency) {
		long previousBalance = lockAndReadBalance(deliveryPartnerId, currency);
		long marginCents = percentOf(orderTotalCents, marginRatePercent);
		return ledgerRepository.save(LcLedgerEntry.marginCredit(
				deliveryPartnerId,
				orderId,
				currency,
				marginRatePercent,
				marginCents,
				Math.addExact(previousBalance, marginCents),
				"%s%% partner margin on order %s".formatted(marginRatePercent.toPlainString(),
						orderPublicId)));
	}

	/**
	 * Compensating entry for a rejected order: DEBITs exactly the original
	 * margin (at the original rate) and links to the reversed entry — whose
	 * UNIQUE constraint makes a second reversal impossible even under bugs.
	 * MANDATORY: must be atomic with the order's status transition.
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public LcLedgerEntry reverseOrderMargin(long deliveryPartnerId, long orderId, UUID orderPublicId) {
		LcLedgerEntry original = ledgerRepository
				.findByOrderIdAndEntryKind(orderId, LedgerEntryKind.MARGIN_CREDIT)
				.orElseThrow(() -> new InvalidStateException(
						"No margin entry exists for this order; nothing to reverse."));
		if (ledgerRepository.existsByReversalOfId(original.getId())) {
			throw new InvalidStateException("The margin for this order was already reversed.");
		}
		long previousBalance = lockAndReadBalance(deliveryPartnerId, original.getCurrency());
		return ledgerRepository.save(LcLedgerEntry.marginReversal(
				deliveryPartnerId,
				orderId,
				original.getCurrency(),
				original.getMarginRatePercent(),
				original.getAmountCents(),
				Math.subtractExact(previousBalance, original.getAmountCents()),
				"Reversal of partner margin on rejected order %s".formatted(orderPublicId),
				original.getId()));
	}

	/**
	 * Records an offline LC payment received from the partner. Capped at the
	 * outstanding balance: overpayments need a deliberate product decision,
	 * not an accidental negative ledger.
	 */
	@Transactional
	public LcLedgerEntry recordSettlement(long deliveryPartnerId, long amountCents,
			String referenceNote) {
		lockPartnerLedger(deliveryPartnerId);
		LcLedgerEntry latest = ledgerRepository
				.findTopByDeliveryPartnerIdOrderByIdDesc(deliveryPartnerId)
				.orElseThrow(() -> new InvalidStateException(
						"This partner has no LC ledger activity to settle."));
		long balance = latest.getBalanceSnapshotCents();
		if (amountCents > balance) {
			throw new InvalidStateException(
					"Settlement exceeds the outstanding balance of " + balance + " cents.");
		}
		return ledgerRepository.save(LcLedgerEntry.settlement(
				deliveryPartnerId,
				latest.getCurrency(),
				amountCents,
				Math.subtractExact(balance, amountCents),
				referenceNote));
	}

	private long lockAndReadBalance(long deliveryPartnerId, String currency) {
		lockPartnerLedger(deliveryPartnerId);
		Optional<LcLedgerEntry> latest = ledgerRepository
				.findTopByDeliveryPartnerIdOrderByIdDesc(deliveryPartnerId);
		// Guard until per-currency ledger accounts exist: one currency per ledger.
		if (latest.isPresent() && !latest.get().getCurrency().equals(currency)) {
			throw new InvalidStateException(
					"This partner's LC ledger is kept in " + latest.get().getCurrency()
							+ "; cannot post a " + currency + " entry.");
		}
		return latest.map(LcLedgerEntry::getBalanceSnapshotCents).orElse(0L);
	}

	private void lockPartnerLedger(long deliveryPartnerId) {
		// Single-bigint advisory lock (the two-arg form is int4/int4 only):
		// namespace in the high 32 bits, partner id in the low 32.
		long lockKey = (((long) LEDGER_LOCK_NAMESPACE) << 32) ^ deliveryPartnerId;
		entityManager.createNativeQuery("select pg_advisory_xact_lock(:key)")
				.setParameter("key", lockKey)
				.getSingleResult();
	}

	/** Half-up rounding on cents — matches how commercial margins are settled. */
	static long percentOf(long amountCents, BigDecimal ratePercent) {
		return new BigDecimal(amountCents)
				.multiply(ratePercent)
				.divide(ONE_HUNDRED, 0, RoundingMode.HALF_UP)
				.longValueExact();
	}

}
