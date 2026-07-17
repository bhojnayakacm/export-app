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
 * One immutable Letter-of-Credit ledger posting. Every column is
 * insert-only — this entity has no update methods and no updated_at by
 * design: corrections are compensating entries, never edits. The persisted
 * rate makes each row self-auditing even if the configured rate changes later.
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

	@Column(nullable = false, updatable = false, length = 3)
	private String currency;

	@Column(name = "margin_rate_percent", updatable = false, precision = 5, scale = 2)
	private BigDecimal marginRatePercent;

	@Column(name = "margin_amount_cents", nullable = false, updatable = false)
	private long marginAmountCents;

	@Column(name = "balance_snapshot_cents", nullable = false, updatable = false)
	private long balanceSnapshotCents;

	@Column(nullable = false, updatable = false, length = 255)
	private String description;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected LcLedgerEntry() {
	}

	LcLedgerEntry(long deliveryPartnerId, Long orderId, LedgerEntryType entryType, String currency,
			BigDecimal marginRatePercent, long marginAmountCents, long balanceSnapshotCents,
			String description) {
		this.publicId = UUID.randomUUID();
		this.deliveryPartnerId = deliveryPartnerId;
		this.orderId = orderId;
		this.entryType = entryType;
		this.currency = currency;
		this.marginRatePercent = marginRatePercent;
		this.marginAmountCents = marginAmountCents;
		this.balanceSnapshotCents = balanceSnapshotCents;
		this.description = description;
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

	public String getCurrency() {
		return currency;
	}

	public BigDecimal getMarginRatePercent() {
		return marginRatePercent;
	}

	public long getMarginAmountCents() {
		return marginAmountCents;
	}

	public long getBalanceSnapshotCents() {
		return balanceSnapshotCents;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public String getDescription() {
		return description;
	}

}
