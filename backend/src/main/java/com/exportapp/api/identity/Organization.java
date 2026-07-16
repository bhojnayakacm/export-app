package com.exportapp.api.identity;

import com.exportapp.api.common.error.InvalidStateException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * A company doing business on the platform — the tenant unit of the system.
 * Every user, order and ledger entry hangs off an organization.
 */
@Entity
@Table(name = "organizations")
public class Organization {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "public_id", nullable = false, updatable = false, unique = true)
	private UUID publicId;

	@Column(nullable = false, length = 200)
	private String name;

	@Column(name = "tax_number", nullable = false, length = 50, unique = true)
	private String taxNumber;

	@Column(name = "license_number", nullable = false, length = 50)
	private String licenseNumber;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private OrganizationType type;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private OrganizationStatus status;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Organization() {
	}

	public Organization(String name, String taxNumber, String licenseNumber, OrganizationType type) {
		this.publicId = UUID.randomUUID();
		this.name = name;
		this.taxNumber = taxNumber;
		this.licenseNumber = licenseNumber;
		this.type = type;
		this.status = OrganizationStatus.PENDING;
	}

	public void approve() {
		if (status != OrganizationStatus.PENDING) {
			throw new InvalidStateException("Only pending organizations can be approved.");
		}
		this.status = OrganizationStatus.APPROVED;
	}

	public void reject() {
		if (status != OrganizationStatus.PENDING) {
			throw new InvalidStateException("Only pending organizations can be rejected.");
		}
		this.status = OrganizationStatus.REJECTED;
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

	public String getTaxNumber() {
		return taxNumber;
	}

	public String getLicenseNumber() {
		return licenseNumber;
	}

	public OrganizationType getType() {
		return type;
	}

	public OrganizationStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

}
