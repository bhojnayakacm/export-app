package com.exportapp.api.orders;

import com.exportapp.api.common.error.InvalidStateException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * A fabricator purchase order — the aggregate root owning its items. Buyer and
 * partner are referenced by internal organization id only (no cross-module
 * entity mapping); the partner's name is snapshotted because orders are
 * historical documents.
 */
@Entity
@Table(name = "orders")
public class Order {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "public_id", nullable = false, updatable = false, unique = true)
	private UUID publicId;

	@Column(name = "organization_id", nullable = false, updatable = false)
	private long organizationId;

	@Column(name = "delivery_partner_id", nullable = false, updatable = false)
	private long deliveryPartnerId;

	@Column(name = "delivery_partner_name", nullable = false, updatable = false, length = 200)
	private String deliveryPartnerName;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private OrderStatus status;

	@Column(nullable = false, length = 3)
	private String currency;

	@Column(name = "total_cents", nullable = false)
	private long totalCents;

	@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id asc")
	private List<OrderItem> items = new ArrayList<>();

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Order() {
	}

	public Order(long organizationId, long deliveryPartnerId, String deliveryPartnerName,
			String currency) {
		this.publicId = UUID.randomUUID();
		this.organizationId = organizationId;
		this.deliveryPartnerId = deliveryPartnerId;
		this.deliveryPartnerName = deliveryPartnerName;
		this.status = OrderStatus.PENDING_PARTNER_APPROVAL;
		this.currency = currency;
		this.totalCents = 0;
	}

	/** Partner accepts the order and starts the final-mile leg. */
	public void markInTransit() {
		requireStatus(OrderStatus.PENDING_PARTNER_APPROVAL, "accepted");
		this.status = OrderStatus.IN_TRANSIT;
	}

	public void markDelivered() {
		requireStatus(OrderStatus.IN_TRANSIT, "marked delivered");
		this.status = OrderStatus.DELIVERED;
	}

	/** Only pending orders can be rejected — the margin reversal keys off this. */
	public void rejectByPartner() {
		requireStatus(OrderStatus.PENDING_PARTNER_APPROVAL, "rejected");
		this.status = OrderStatus.REJECTED_BY_PARTNER;
	}

	private void requireStatus(OrderStatus expected, String action) {
		if (status != expected) {
			throw new InvalidStateException(
					"Order cannot be " + action + " while in status " + status + ".");
		}
	}

	/** Adds a snapshotted line and keeps the order total consistent. */
	public OrderItem addItem(long productVariantId, int quantity, long snapshotPriceCents,
			String snapshotSpecsJson) {
		OrderItem item = new OrderItem(this, productVariantId, quantity, snapshotPriceCents,
				snapshotSpecsJson);
		items.add(item);
		this.totalCents = Math.addExact(this.totalCents,
				Math.multiplyExact((long) quantity, snapshotPriceCents));
		return item;
	}

	public Long getId() {
		return id;
	}

	public UUID getPublicId() {
		return publicId;
	}

	public long getOrganizationId() {
		return organizationId;
	}

	public long getDeliveryPartnerId() {
		return deliveryPartnerId;
	}

	public String getDeliveryPartnerName() {
		return deliveryPartnerName;
	}

	public OrderStatus getStatus() {
		return status;
	}

	public String getCurrency() {
		return currency;
	}

	public long getTotalCents() {
		return totalCents;
	}

	public List<OrderItem> getItems() {
		return items;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
