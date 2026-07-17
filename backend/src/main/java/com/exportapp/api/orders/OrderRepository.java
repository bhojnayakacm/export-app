package com.exportapp.api.orders;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long> {

	List<Order> findTop100ByOrganizationIdOrderByIdDesc(long organizationId);

	/** Tenant-scoped detail fetch: the org filter IS the isolation boundary. */
	@Query("""
			select o from Order o
			left join fetch o.items
			where o.publicId = :publicId and o.organizationId = :organizationId
			""")
	Optional<Order> findDetailByPublicIdAndOrganizationId(UUID publicId, long organizationId);

}
