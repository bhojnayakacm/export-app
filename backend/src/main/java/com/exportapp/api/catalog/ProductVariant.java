package com.exportapp.api.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * A sellable configuration of a product: dimensions × thickness × finish with
 * a base price in integer minor units (cents) + ISO-4217 currency.
 *
 * <p>Millimetres are canonical. The database also holds GENERATED inch columns
 * (width_inches/height_inches) for SQL consumers; they are deliberately not
 * mapped here — Java derives inches from mm with the same rounding
 * ({@link #toInches(int)}), so there is exactly one source of truth per layer.
 */
@Entity
@Table(name = "product_variants")
public class ProductVariant {

	private static final BigDecimal MM_PER_INCH = new BigDecimal("25.4");

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "public_id", nullable = false, updatable = false, unique = true)
	private UUID publicId;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "product_id", nullable = false, updatable = false)
	private Product product;

	@Column(name = "width_mm", nullable = false)
	private int widthMm;

	@Column(name = "height_mm", nullable = false)
	private int heightMm;

	@Column(name = "thickness_mm", nullable = false)
	private int thicknessMm;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private Finish finish;

	@Column(name = "base_price_cents", nullable = false)
	private long basePriceCents;

	@Column(nullable = false, length = 3)
	private String currency;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected ProductVariant() {
	}

	public ProductVariant(Product product, int widthMm, int heightMm, int thicknessMm, Finish finish,
			long basePriceCents, String currency) {
		this.publicId = UUID.randomUUID();
		this.product = product;
		this.widthMm = widthMm;
		this.heightMm = heightMm;
		this.thicknessMm = thicknessMm;
		this.finish = finish;
		this.basePriceCents = basePriceCents;
		this.currency = currency;
	}

	public void update(int widthMm, int heightMm, int thicknessMm, Finish finish, long basePriceCents,
			String currency) {
		this.widthMm = widthMm;
		this.heightMm = heightMm;
		this.thicknessMm = thicknessMm;
		this.finish = finish;
		this.basePriceCents = basePriceCents;
		this.currency = currency;
	}

	/** Same rounding as the database's generated inch columns: half-up to 2 dp. */
	public static BigDecimal toInches(int millimetres) {
		return BigDecimal.valueOf(millimetres).divide(MM_PER_INCH, 2, RoundingMode.HALF_UP);
	}

	public Long getId() {
		return id;
	}

	public UUID getPublicId() {
		return publicId;
	}

	public Product getProduct() {
		return product;
	}

	public int getWidthMm() {
		return widthMm;
	}

	public int getHeightMm() {
		return heightMm;
	}

	public int getThicknessMm() {
		return thicknessMm;
	}

	public Finish getFinish() {
		return finish;
	}

	public long getBasePriceCents() {
		return basePriceCents;
	}

	public String getCurrency() {
		return currency;
	}

}
