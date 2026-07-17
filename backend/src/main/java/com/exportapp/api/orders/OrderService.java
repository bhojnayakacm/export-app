package com.exportapp.api.orders;

import com.exportapp.api.catalog.ProductVariant;
import com.exportapp.api.catalog.VariantLookup;
import com.exportapp.api.catalog.VariantLookup.OrderableVariant;
import com.exportapp.api.common.error.InvalidStateException;
import com.exportapp.api.common.error.ResourceNotFoundException;
import com.exportapp.api.common.security.AuthenticatedPrincipal;
import com.exportapp.api.identity.OrganizationDirectory;
import com.exportapp.api.identity.OrganizationDirectory.PartnerRef;
import com.exportapp.api.identity.OrganizationType;
import com.exportapp.api.ledger.LcLedgerService;
import com.exportapp.api.orders.web.dto.OrderItemResponse;
import com.exportapp.api.orders.web.dto.OrderLine;
import com.exportapp.api.orders.web.dto.OrderResponse;
import com.exportapp.api.orders.web.dto.OrderSummaryResponse;
import com.exportapp.api.orders.web.dto.PlaceOrderRequest;
import com.exportapp.api.orders.web.dto.SnapshotSpecs;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class OrderService {

	private static final Logger log = LoggerFactory.getLogger(OrderService.class);

	private final OrderRepository orderRepository;
	private final VariantLookup variantLookup;
	private final OrganizationDirectory organizationDirectory;
	private final LcLedgerService ledgerService;
	private final ObjectMapper objectMapper;

	OrderService(OrderRepository orderRepository, VariantLookup variantLookup,
			OrganizationDirectory organizationDirectory, LcLedgerService ledgerService,
			ObjectMapper objectMapper) {
		this.orderRepository = orderRepository;
		this.variantLookup = variantLookup;
		this.organizationDirectory = organizationDirectory;
		this.ledgerService = ledgerService;
		this.objectMapper = objectMapper;
	}

	/**
	 * Places an order: validates buyer and partner, snapshots every line
	 * (price + specs), and records the partner's margin in the LC ledger —
	 * all in one transaction, so an order without its ledger posting (or vice
	 * versa) cannot exist.
	 */
	@Transactional
	public OrderResponse placeOrder(AuthenticatedPrincipal principal, PlaceOrderRequest request) {
		if (OrganizationType.EXPORTER.name().equals(principal.organizationType())) {
			throw new InvalidStateException("The platform organization cannot place orders.");
		}
		if (!organizationDirectory.isApproved(principal.organizationId())) {
			throw new InvalidStateException("Your organization must be approved before placing orders.");
		}

		PartnerRef partner = organizationDirectory
				.findApprovedDeliveryPartner(request.deliveryPartnerId())
				.orElseThrow(() -> new ResourceNotFoundException("Delivery partner not found."));
		if (partner.id() == principal.organizationId()) {
			throw new InvalidStateException("You cannot select your own organization as delivery partner.");
		}

		// Merge duplicate variant lines defensively.
		Map<UUID, Integer> quantities = new LinkedHashMap<>();
		for (OrderLine line : request.items()) {
			quantities.merge(line.variantId(), line.quantity(), Integer::sum);
		}

		Map<UUID, OrderableVariant> variants = variantLookup
				.findOrderableByPublicIds(quantities.keySet()).stream()
				.collect(Collectors.toMap(OrderableVariant::publicId, Function.identity()));
		if (variants.size() != quantities.size()) {
			throw new ResourceNotFoundException("One or more items are no longer available.");
		}

		List<String> currencies = variants.values().stream()
				.map(OrderableVariant::currency).distinct().toList();
		if (currencies.size() != 1) {
			throw new InvalidStateException(
					"All items in one order must share a currency; please order them separately.");
		}

		Order order = new Order(principal.organizationId(), partner.id(), partner.name(),
				currencies.getFirst());
		for (Map.Entry<UUID, Integer> entry : quantities.entrySet()) {
			OrderableVariant variant = variants.get(entry.getKey());
			order.addItem(variant.id(), entry.getValue(), variant.basePriceCents(),
					objectMapper.writeValueAsString(toSnapshot(variant)));
		}
		orderRepository.save(order);

		ledgerService.recordOrderMargin(partner.id(), order.getId(), order.getPublicId(),
				order.getTotalCents(), order.getCurrency());

		log.info("Order {} placed by org {} via partner {} for {} {}", order.getPublicId(),
				principal.organizationId(), partner.publicId(), order.getTotalCents(),
				order.getCurrency());
		return toResponse(order);
	}

	@Transactional(readOnly = true)
	public List<OrderSummaryResponse> myOrders(AuthenticatedPrincipal principal) {
		return orderRepository.findTop100ByOrganizationIdOrderByIdDesc(principal.organizationId())
				.stream()
				.map(OrderSummaryResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public OrderResponse orderDetail(AuthenticatedPrincipal principal, UUID publicId) {
		Order order = orderRepository
				.findDetailByPublicIdAndOrganizationId(publicId, principal.organizationId())
				.orElseThrow(() -> new ResourceNotFoundException("Order not found."));
		return toResponse(order);
	}

	private static SnapshotSpecs toSnapshot(OrderableVariant variant) {
		return new SnapshotSpecs(
				variant.publicId().toString(),
				variant.productName(),
				variant.categoryName(),
				variant.widthMm(),
				variant.heightMm(),
				ProductVariant.toInches(variant.widthMm()),
				ProductVariant.toInches(variant.heightMm()),
				variant.thicknessMm(),
				variant.finish().name(),
				variant.currency());
	}

	private OrderResponse toResponse(Order order) {
		List<OrderItemResponse> items = order.getItems().stream()
				.map(item -> new OrderItemResponse(
						item.getQuantity(),
						item.getSnapshotPriceCents(),
						Math.multiplyExact((long) item.getQuantity(), item.getSnapshotPriceCents()),
						objectMapper.readValue(item.getSnapshotSpecs(), SnapshotSpecs.class)))
				.toList();
		return new OrderResponse(order.getPublicId(), order.getStatus(),
				order.getDeliveryPartnerName(), order.getCurrency(), order.getTotalCents(),
				order.getCreatedAt(), items);
	}

}
