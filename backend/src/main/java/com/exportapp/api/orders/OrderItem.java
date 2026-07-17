package com.exportapp.api.orders;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * One order line. The referenced variant is stored as a plain id (module
 * boundary — no JPA association into the catalog), and everything a human
 * needs to read the line later lives in the immutable JSONB snapshot.
 */
@Entity
@Table(name = "order_items")
public class OrderItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id", nullable = false, updatable = false)
	private Order order;

	@Column(name = "product_variant_id", nullable = false, updatable = false)
	private long productVariantId;

	@Column(nullable = false, updatable = false)
	private int quantity;

	@Column(name = "snapshot_price_cents", nullable = false, updatable = false)
	private long snapshotPriceCents;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "snapshot_specs", nullable = false, updatable = false)
	private String snapshotSpecs;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected OrderItem() {
	}

	OrderItem(Order order, long productVariantId, int quantity, long snapshotPriceCents,
			String snapshotSpecs) {
		this.order = order;
		this.productVariantId = productVariantId;
		this.quantity = quantity;
		this.snapshotPriceCents = snapshotPriceCents;
		this.snapshotSpecs = snapshotSpecs;
	}

	public Long getId() {
		return id;
	}

	public long getProductVariantId() {
		return productVariantId;
	}

	public int getQuantity() {
		return quantity;
	}

	public long getSnapshotPriceCents() {
		return snapshotPriceCents;
	}

	public String getSnapshotSpecs() {
		return snapshotSpecs;
	}

}
