package com.exportapp.api.ledger;

import com.exportapp.api.config.AppProperties;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Appends to the immutable LC ledger. Balance snapshots require strictly
 * serial appends per partner, so every write first takes a transaction-scoped
 * PostgreSQL advisory lock keyed by partner id — concurrent orders for the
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
	 * Records the partner's margin for a freshly placed order as a CREDIT
	 * posting. MANDATORY propagation: this must commit or roll back atomically
	 * with the order that caused it.
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public LcLedgerEntry recordOrderMargin(long deliveryPartnerId, long orderId, UUID orderPublicId,
			long orderTotalCents, String currency) {
		lockPartnerLedger(deliveryPartnerId);

		long previousBalance = ledgerRepository
				.findTopByDeliveryPartnerIdOrderByIdDesc(deliveryPartnerId)
				.map(LcLedgerEntry::getBalanceSnapshotCents)
				.orElse(0L);
		long marginCents = percentOf(orderTotalCents, marginRatePercent);

		return ledgerRepository.save(new LcLedgerEntry(
				deliveryPartnerId,
				orderId,
				LedgerEntryType.CREDIT,
				currency,
				marginRatePercent,
				marginCents,
				Math.addExact(previousBalance, marginCents),
				"%s%% partner margin on order %s".formatted(marginRatePercent.toPlainString(),
						orderPublicId)));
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
