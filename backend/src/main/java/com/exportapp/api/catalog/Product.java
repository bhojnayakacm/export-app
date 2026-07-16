package com.exportapp.api.catalog;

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
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "products")
public class Product {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "public_id", nullable = false, updatable = false, unique = true)
	private UUID publicId;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "category_id", nullable = false)
	private Category category;

	@Column(nullable = false, length = 200)
	private String name;

	@Column(name = "base_image_url", length = 1024)
	private String baseImageUrl;

	@Column(name = "is_active", nullable = false)
	private boolean active = true;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Product() {
	}

	public Product(Category category, String name, String baseImageUrl, boolean active) {
		this.publicId = UUID.randomUUID();
		this.category = category;
		this.name = name;
		this.baseImageUrl = baseImageUrl;
		this.active = active;
	}

	public void update(Category category, String name, String baseImageUrl, boolean active) {
		this.category = category;
		this.name = name;
		this.baseImageUrl = baseImageUrl;
		this.active = active;
	}

	public Long getId() {
		return id;
	}

	public UUID getPublicId() {
		return publicId;
	}

	public Category getCategory() {
		return category;
	}

	public String getName() {
		return name;
	}

	public String getBaseImageUrl() {
		return baseImageUrl;
	}

	public boolean isActive() {
		return active;
	}

}
