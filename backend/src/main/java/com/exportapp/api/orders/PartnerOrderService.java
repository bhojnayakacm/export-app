package com.exportapp.api.orders;

import com.exportapp.api.common.error.InvalidStateException;
import com.exportapp.api.common.error.ResourceNotFoundException;
import com.exportapp.api.common.security.AuthenticatedPrincipal;
import com.exportapp.api.identity.OrganizationDirectory;
import com.exportapp.api.ledger.LcLedgerService;
import com.exportapp.api.orders.OrderRepository.OrderItemCountRow;
import com.exportapp.api.orders.web.dto.PartnerOrderSummary;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fulfilment operations for the assigned delivery partner. Ownership is the
 * isolation boundary: every read/write is scoped by the token's org id being
 * the order's delivery partner.
 */
@Service
public class PartnerOrderService {

	private static final Logger log = LoggerFactory.getLogger(PartnerOrderService.class);

	private final OrderRepository orderRepository;
	private final OrganizationDirectory organizationDirectory;
	private final LcLedgerService ledgerService;

	PartnerOrderService(OrderRepository orderRepository,
			OrganizationDirectory organizationDirectory, LcLedgerService ledgerService) {
		this.orderRepository = orderRepository;
		this.organizationDirectory = organizationDirectory;
		this.ledgerService = ledgerService;
	}

	@Transactional(readOnly = true)
	public List<PartnerOrderSummary> assignedOrders(AuthenticatedPrincipal principal) {
		List<Order> orders = orderRepository
				.findTop100ByDeliveryPartnerIdOrderByIdDesc(principal.organizationId());
		List<Long> orderIds = orders.stream().map(Order::getId).toList();
		Map<Long, Long> itemCounts = orderIds.isEmpty()
				? Map.of()
				: orderRepository.countItemsByOrderIds(orderIds).stream()
						.collect(Collectors.toMap(OrderItemCountRow::getOrderId,
								OrderItemCountRow::getItemCount));
		Map<Long, String> buyerNames = organizationNames(orders);
		return orders.stream()
				.map(order -> PartnerOrderSummary.from(order,
						buyerNames.getOrDefault(order.getOrganizationId(), "Unknown buyer"),
						itemCounts.getOrDefault(order.getId(), 0L)))
				.toList();
	}

	/**
	 * State machine transition. Rejecting a pending order atomically posts the
	 * compensating MARGIN_REVERSAL to the partner's LC ledger.
	 */
	@Transactional
	public PartnerOrderSummary updateStatus(AuthenticatedPrincipal principal, UUID orderPublicId,
			OrderStatus targetStatus) {
		Order order = orderRepository
				.findByPublicIdAndDeliveryPartnerId(orderPublicId, principal.organizationId())
				.orElseThrow(() -> new ResourceNotFoundException("Order not found."));

		switch (targetStatus) {
			case IN_TRANSIT -> order.markInTransit();
			case DELIVERED -> order.markDelivered();
			case REJECTED_BY_PARTNER -> {
				order.rejectByPartner();
				ledgerService.reverseOrderMargin(order.getDeliveryPartnerId(), order.getId(),
						order.getPublicId());
			}
			default -> throw new InvalidStateException(
					"Orders cannot be moved to status " + targetStatus + ".");
		}

		log.info("Order {} moved to {} by partner {}", order.getPublicId(), order.getStatus(),
				principal.organizationId());
		String buyerName = organizationNames(List.of(order))
				.getOrDefault(order.getOrganizationId(), "Unknown buyer");
		long itemCount = orderRepository.countItemsByOrderIds(List.of(order.getId())).stream()
				.findFirst().map(OrderItemCountRow::getItemCount).orElse(0L);
		return PartnerOrderSummary.from(order, buyerName, itemCount);
	}

	private Map<Long, String> organizationNames(List<Order> orders) {
		List<Long> buyerIds = orders.stream().map(Order::getOrganizationId).distinct().toList();
		return buyerIds.isEmpty() ? Map.of() : organizationDirectory.organizationNames(buyerIds);
	}

}
