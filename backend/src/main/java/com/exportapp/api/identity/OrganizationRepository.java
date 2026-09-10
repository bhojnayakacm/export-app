package com.exportapp.api.identity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

	boolean existsByTaxNumber(String taxNumber);

	Optional<Organization> findByPublicId(UUID publicId);

	List<Organization> findTop500ByStatusOrderByCreatedAtAsc(OrganizationStatus status);

	List<Organization> findTop500ByTypeAndStatusOrderByNameAsc(OrganizationType type,
			OrganizationStatus status);

	List<Organization> findTop500ByTypeOrderByNameAsc(OrganizationType type);

}
