package com.exportapp.api.identity;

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
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * An organization's billing or delivery address. Kept relational (3NF) so
 * logistics can run typed, indexable queries; orders snapshot a copy at order
 * time instead of referencing this mutable row.
 */
@Entity
@Table(name = "addresses")
public class Address {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "organization_id", nullable = false, updatable = false)
	private Organization organization;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 32)
	private AddressType type;

	@Column(nullable = false, length = 255)
	private String street;

	@Column(nullable = false, length = 120)
	private String city;

	@Column(nullable = false, length = 120)
	private String state;

	@Column(nullable = false, length = 20)
	private String zip;

	@Column(nullable = false, length = 2)
	private String country;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Address() {
	}

	public Address(Organization organization, AddressType type, String street, String city,
			String state, String zip, String country) {
		this.organization = organization;
		this.type = type;
		this.street = street;
		this.city = city;
		this.state = state;
		this.zip = zip;
		this.country = country;
	}

	public Long getId() {
		return id;
	}

	public Organization getOrganization() {
		return organization;
	}

	public AddressType getType() {
		return type;
	}

	public String getStreet() {
		return street;
	}

	public String getCity() {
		return city;
	}

	public String getState() {
		return state;
	}

	public String getZip() {
		return zip;
	}

	public String getCountry() {
		return country;
	}

}
