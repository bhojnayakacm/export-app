package com.exportapp.api.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * A material category (Marble, Quartz, …). Carries the internal coordinator
 * address used later to route orders of this material type.
 */
@Entity
@Table(name = "categories")
public class Category {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "public_id", nullable = false, updatable = false, unique = true)
	private UUID publicId;

	@Column(nullable = false, length = 120, unique = true)
	private String name;

	@Column(columnDefinition = "text")
	private String description;

	@Column(name = "coordinator_email", nullable = false, length = 254)
	private String coordinatorEmail;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Category() {
	}

	public Category(String name, String description, String coordinatorEmail) {
		this.publicId = UUID.randomUUID();
		this.name = name;
		this.description = description;
		this.coordinatorEmail = coordinatorEmail;
	}

	public void update(String name, String description, String coordinatorEmail) {
		this.name = name;
		this.description = description;
		this.coordinatorEmail = coordinatorEmail;
	}

	public Long getId() {
		return id;
	}

	public UUID getPublicId() {
		return publicId;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public String getCoordinatorEmail() {
		return coordinatorEmail;
	}

}
