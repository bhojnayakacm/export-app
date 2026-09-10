package com.exportapp.api.orders;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long> {

	List<Order> findTop100ByOrganizationIdOrderByIdDesc(long organizationId);

	List<Order> findTop100ByDeliveryPartnerIdOrderByIdDesc(long deliveryPartnerId);

	Optional<Order> findByPublicIdAndDeliveryPartnerId(UUID publicId, long deliveryPartnerId);

	@Query("""
			select i.order.id as orderId, count(i) as itemCount
			from OrderItem i
			where i.order.id in :orderIds
			group by i.order.id
			""")
	List<OrderItemCountRow> countItemsByOrderIds(Collection<Long> orderIds);

	interface OrderItemCountRow {

		Long getOrderId();

		long getItemCount();

	}

	/** Tenant-scoped detail fetch: the org filter IS the isolation boundary. */
	@Query("""
			select o from Order o
			left join fetch o.items
			where o.publicId = :publicId and o.organizationId = :organizationId
			""")
	Optional<Order> findDetailByPublicIdAndOrganizationId(UUID publicId, long organizationId);

}
