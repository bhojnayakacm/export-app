package com.exportapp.api.ledger;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;

/**
 * One immutable Letter-of-Credit ledger posting. Insert-only by design: no
 * update methods, no updated_at — corrections are compensating entries
 * ({@code reversalOfId} links them; its UNIQUE constraint makes
 * double-reversal impossible). Amounts are absolute values; direction comes
 * from {@link LedgerEntryType}, semantics from {@link LedgerEntryKind}.
 */
@Entity
@Table(name = "lc_ledgers")
public class LcLedgerEntry {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "public_id", nullable = false, updatable = false, unique = true)
	private UUID publicId;

	@Column(name = "delivery_partner_id", nullable = false, updatable = false)
	private long deliveryPartnerId;

	@Column(name = "order_id", updatable = false)
	private Long orderId;

	@Enumerated(EnumType.STRING)
	@Column(name = "entry_type", nullable = false, updatable = false, length = 16)
	private LedgerEntryType entryType;

	@Enumerated(EnumType.STRING)
	@Column(name = "entry_kind", nullable = false, updatable = false, length = 32)
	private LedgerEntryKind entryKind;

	@Column(nullable = false, updatable = false, length = 3)
	private String currency;

	@Column(name = "margin_rate_percent", updatable = false, precision = 5, scale = 2)
	private BigDecimal marginRatePercent;

	@Column(name = "amount_cents", nullable = false, updatable = false)
	private long amountCents;

	@Column(name = "balance_snapshot_cents", nullable = false, updatable = false)
	private long balanceSnapshotCents;

	@Column(nullable = false, updatable = false, length = 255)
	private String description;

	@Column(name = "reference_note", updatable = false, length = 120)
	private String referenceNote;

	@Column(name = "reversal_of_id", updatable = false)
	private Long reversalOfId;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected LcLedgerEntry() {
	}

	private LcLedgerEntry(long deliveryPartnerId, Long orderId, LedgerEntryType entryType,
			LedgerEntryKind entryKind, String currency, BigDecimal marginRatePercent, long amountCents,
			long balanceSnapshotCents, String description, String referenceNote, Long reversalOfId) {
		this.publicId = UUID.randomUUID();
		this.deliveryPartnerId = deliveryPartnerId;
		this.orderId = orderId;
		this.entryType = entryType;
		this.entryKind = entryKind;
		this.currency = currency;
		this.marginRatePercent = marginRatePercent;
		this.amountCents = amountCents;
		this.balanceSnapshotCents = balanceSnapshotCents;
		this.description = description;
		this.referenceNote = referenceNote;
		this.reversalOfId = reversalOfId;
	}

	static LcLedgerEntry marginCredit(long deliveryPartnerId, long orderId, String currency,
			BigDecimal ratePercent, long amountCents, long balanceSnapshotCents, String description) {
		return new LcLedgerEntry(deliveryPartnerId, orderId, LedgerEntryType.CREDIT,
				LedgerEntryKind.MARGIN_CREDIT, currency, ratePercent, amountCents,
				balanceSnapshotCents, description, null, null);
	}

	static LcLedgerEntry marginReversal(long deliveryPartnerId, long orderId, String currency,
			BigDecimal ratePercent, long amountCents, long balanceSnapshotCents, String description,
			long reversalOfId) {
		return new LcLedgerEntry(deliveryPartnerId, orderId, LedgerEntryType.DEBIT,
				LedgerEntryKind.MARGIN_REVERSAL, currency, ratePercent, amountCents,
				balanceSnapshotCents, description, null, reversalOfId);
	}

	static LcLedgerEntry settlement(long deliveryPartnerId, String currency, long amountCents,
			long balanceSnapshotCents, String referenceNote) {
		return new LcLedgerEntry(deliveryPartnerId, null, LedgerEntryType.DEBIT,
				LedgerEntryKind.SETTLEMENT, currency, null, amountCents, balanceSnapshotCents,
				"LC settlement received from partner", referenceNote, null);
	}

	public Long getId() {
		return id;
	}

	public UUID getPublicId() {
		return publicId;
	}

	public long getDeliveryPartnerId() {
		return deliveryPartnerId;
	}

	public Long getOrderId() {
		return orderId;
	}

	public LedgerEntryType getEntryType() {
		return entryType;
	}

	public LedgerEntryKind getEntryKind() {
		return entryKind;
	}

	public String getCurrency() {
		return currency;
	}

	public BigDecimal getMarginRatePercent() {
		return marginRatePercent;
	}

	public long getAmountCents() {
		return amountCents;
	}

	public long getBalanceSnapshotCents() {
		return balanceSnapshotCents;
	}

	public String getDescription() {
		return description;
	}

	public String getReferenceNote() {
		return referenceNote;
	}

	public Long getReversalOfId() {
		return reversalOfId;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
