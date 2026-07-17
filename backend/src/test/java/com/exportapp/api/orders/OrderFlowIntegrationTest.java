package com.exportapp.api.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.exportapp.api.TestcontainersConfiguration;
import com.exportapp.api.identity.OrganizationRepository;
import com.exportapp.api.ledger.LcLedgerEntry;
import com.exportapp.api.ledger.LcLedgerRepository;
import com.exportapp.api.ledger.LedgerEntryType;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

/**
 * Checkout flow: order placement with snapshotted items, the 15% margin math,
 * the immutable LC ledger with running balance snapshots, and tenant isolation
 * of order reads.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OrderFlowIntegrationTest {

	private static final String ADMIN_EMAIL = "admin@exportapp.local";
	private static final String ADMIN_PASSWORD = "exportapp-admin-dev-1";
	private static final String PASSWORD = "correct-horse-42";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private LcLedgerRepository ledgerRepository;

	@Autowired
	private OrganizationRepository organizationRepository;

	@Test
	void placingAnOrder_snapshotsItems_andCreditsPartnerMargin() throws Exception {
		String adminToken = adminToken();
		String productId = createProductWithCategory(adminToken);
		String variantA = addVariant(adminToken, productId, 3200, 1600, 20, "POLISHED", 45000);
		String variantB = addVariant(adminToken, productId, 3200, 1600, 30, "MATT", 42500);

		Actor buyer = approvedActor(adminToken, "STANDARD_FABRICATOR");
		Actor partner = approvedActor(adminToken, "DELIVERY_PARTNER");

		MvcResult result = mockMvc.perform(post("/api/v1/orders")
				.header("Authorization", "Bearer " + buyer.token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"deliveryPartnerId", partner.organizationId,
						"items", List.of(
								Map.of("variantId", variantA, "quantity", 2),
								Map.of("variantId", variantB, "quantity", 1))))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING_PARTNER_APPROVAL"))
				.andExpect(jsonPath("$.totalCents").value(132500))
				.andExpect(jsonPath("$.currency").value("USD"))
				.andExpect(jsonPath("$.items.length()").value(2))
				.andExpect(jsonPath("$.items[0].lineTotalCents").value(90000))
				.andExpect(jsonPath("$.items[0].specs.widthMm").value(3200))
				.andExpect(jsonPath("$.items[0].specs.widthInches").value(125.98))
				.andExpect(jsonPath("$.items[0].specs.finish").value("POLISHED"))
				.andExpect(jsonPath("$.items[0].specs.productName").isNotEmpty())
				.andReturn();
		String orderPublicId = objectMapper.readTree(result.getResponse().getContentAsString())
				.get("id").asText();

		// Exactly one immutable CREDIT posting: 15% of 132500 = 19875.
		long partnerInternalId = internalOrganizationId(partner.organizationId);
		List<LcLedgerEntry> entries = ledgerRepository
				.findAllByDeliveryPartnerIdOrderByIdAsc(partnerInternalId);
		assertThat(entries).hasSize(1);
		LcLedgerEntry entry = entries.getFirst();
		assertThat(entry.getEntryType()).isEqualTo(LedgerEntryType.CREDIT);
		assertThat(entry.getMarginAmountCents()).isEqualTo(19875);
		assertThat(entry.getBalanceSnapshotCents()).isEqualTo(19875);
		assertThat(entry.getMarginRatePercent()).isEqualByComparingTo("15.00");
		assertThat(entry.getCurrency()).isEqualTo("USD");
		assertThat(entry.getOrderId()).isNotNull();
		assertThat(entry.getDescription()).contains(orderPublicId);
	}

	@Test
	void subsequentOrders_accumulateTheBalanceSnapshot_withHalfUpRounding() throws Exception {
		String adminToken = adminToken();
		String productId = createProductWithCategory(adminToken);
		String bigVariant = addVariant(adminToken, productId, 3000, 1500, 20, "POLISHED", 45000);
		// 33 cents → 15% = 4.95 → rounds half-up to 5.
		String tinyVariant = addVariant(adminToken, productId, 100, 100, 20, "MATT", 33);

		Actor buyer = approvedActor(adminToken, "STANDARD_FABRICATOR");
		Actor partner = approvedActor(adminToken, "DELIVERY_PARTNER");

		placeOrder(buyer.token, partner.organizationId, bigVariant, 2); // margin 13500
		placeOrder(buyer.token, partner.organizationId, tinyVariant, 1); // margin 5

		List<LcLedgerEntry> entries = ledgerRepository
				.findAllByDeliveryPartnerIdOrderByIdAsc(internalOrganizationId(partner.organizationId));
		assertThat(entries).hasSize(2);
		assertThat(entries.get(0).getMarginAmountCents()).isEqualTo(13500);
		assertThat(entries.get(0).getBalanceSnapshotCents()).isEqualTo(13500);
		assertThat(entries.get(1).getMarginAmountCents()).isEqualTo(5);
		assertThat(entries.get(1).getBalanceSnapshotCents()).isEqualTo(13505);
	}

	@Test
	void duplicateVariantLines_areMergedIntoOne() throws Exception {
		String adminToken = adminToken();
		String productId = createProductWithCategory(adminToken);
		String variant = addVariant(adminToken, productId, 3200, 1600, 20, "HONED", 10000);

		Actor buyer = approvedActor(adminToken, "STANDARD_FABRICATOR");
		Actor partner = approvedActor(adminToken, "DELIVERY_PARTNER");

		mockMvc.perform(post("/api/v1/orders")
				.header("Authorization", "Bearer " + buyer.token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"deliveryPartnerId", partner.organizationId,
						"items", List.of(
								Map.of("variantId", variant, "quantity", 1),
								Map.of("variantId", variant, "quantity", 2))))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.items.length()").value(1))
				.andExpect(jsonPath("$.items[0].quantity").value(3))
				.andExpect(jsonPath("$.totalCents").value(30000));
	}

	@Test
	void pendingBuyers_andThePlatform_cannotOrder() throws Exception {
		String adminToken = adminToken();
		String productId = createProductWithCategory(adminToken);
		String variant = addVariant(adminToken, productId, 3200, 1600, 20, "POLISHED", 10000);
		Actor partner = approvedActor(adminToken, "DELIVERY_PARTNER");

		Actor pendingBuyer = registeredActor("STANDARD_FABRICATOR");
		mockMvc.perform(post("/api/v1/orders")
				.header("Authorization", "Bearer " + pendingBuyer.token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(orderJson(partner.organizationId, variant, 1)))
				.andExpect(status().isConflict());

		mockMvc.perform(post("/api/v1/orders")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(orderJson(partner.organizationId, variant, 1)))
				.andExpect(status().isConflict());
	}

	@Test
	void partnerMustBeAnApprovedDeliveryPartner() throws Exception {
		String adminToken = adminToken();
		String productId = createProductWithCategory(adminToken);
		String variant = addVariant(adminToken, productId, 3200, 1600, 20, "POLISHED", 10000);
		Actor buyer = approvedActor(adminToken, "STANDARD_FABRICATOR");

		// A standard fabricator is not selectable as partner.
		Actor fabricator = approvedActor(adminToken, "STANDARD_FABRICATOR");
		mockMvc.perform(post("/api/v1/orders")
				.header("Authorization", "Bearer " + buyer.token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(orderJson(fabricator.organizationId, variant, 1)))
				.andExpect(status().isNotFound());

		// A pending delivery partner is not selectable either.
		Actor pendingPartner = registeredActor("DELIVERY_PARTNER");
		mockMvc.perform(post("/api/v1/orders")
				.header("Authorization", "Bearer " + buyer.token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(orderJson(pendingPartner.organizationId, variant, 1)))
				.andExpect(status().isNotFound());
	}

	@Test
	void aPartner_cannotDeliverItsOwnOrder() throws Exception {
		String adminToken = adminToken();
		String productId = createProductWithCategory(adminToken);
		String variant = addVariant(adminToken, productId, 3200, 1600, 20, "POLISHED", 10000);
		Actor partner = approvedActor(adminToken, "DELIVERY_PARTNER");

		mockMvc.perform(post("/api/v1/orders")
				.header("Authorization", "Bearer " + partner.token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(orderJson(partner.organizationId, variant, 1)))
				.andExpect(status().isConflict());
	}

	@Test
	void unknownOrInactiveVariants_areRejected() throws Exception {
		String adminToken = adminToken();
		Actor buyer = approvedActor(adminToken, "STANDARD_FABRICATOR");
		Actor partner = approvedActor(adminToken, "DELIVERY_PARTNER");

		mockMvc.perform(post("/api/v1/orders")
				.header("Authorization", "Bearer " + buyer.token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(orderJson(partner.organizationId, UUID.randomUUID().toString(), 1)))
				.andExpect(status().isNotFound());

		String categoryId = createCategory(adminToken);
		String inactiveProduct = createProduct(adminToken, categoryId, false);
		String inactiveVariant = addVariant(adminToken, inactiveProduct, 3000, 1500, 20, "MATT", 5000);
		mockMvc.perform(post("/api/v1/orders")
				.header("Authorization", "Bearer " + buyer.token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(orderJson(partner.organizationId, inactiveVariant, 1)))
				.andExpect(status().isNotFound());
	}

	@Test
	void mixedCurrencies_inOneOrder_areRejected() throws Exception {
		String adminToken = adminToken();
		String categoryId = createCategory(adminToken);
		String productUsd = createProduct(adminToken, categoryId, true);
		String productEur = createProduct(adminToken, categoryId, true);
		String usdVariant = addVariant(adminToken, productUsd, 3200, 1600, 20, "POLISHED", 10000);
		String eurVariant = addVariantWithCurrency(adminToken, productEur, "EUR");

		Actor buyer = approvedActor(adminToken, "STANDARD_FABRICATOR");
		Actor partner = approvedActor(adminToken, "DELIVERY_PARTNER");

		mockMvc.perform(post("/api/v1/orders")
				.header("Authorization", "Bearer " + buyer.token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"deliveryPartnerId", partner.organizationId,
						"items", List.of(
								Map.of("variantId", usdVariant, "quantity", 1),
								Map.of("variantId", eurVariant, "quantity", 1))))))
				.andExpect(status().isConflict());
	}

	@Test
	void orderReads_areTenantIsolated() throws Exception {
		String adminToken = adminToken();
		String productId = createProductWithCategory(adminToken);
		String variant = addVariant(adminToken, productId, 3200, 1600, 20, "POLISHED", 10000);

		Actor buyerA = approvedActor(adminToken, "STANDARD_FABRICATOR");
		Actor buyerB = approvedActor(adminToken, "STANDARD_FABRICATOR");
		Actor partner = approvedActor(adminToken, "DELIVERY_PARTNER");

		String orderId = placeOrder(buyerA.token, partner.organizationId, variant, 1);

		mockMvc.perform(get("/api/v1/orders/{id}", orderId)
				.header("Authorization", "Bearer " + buyerA.token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(orderId));
		mockMvc.perform(get("/api/v1/orders/{id}", orderId)
				.header("Authorization", "Bearer " + buyerB.token))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/v1/orders").header("Authorization", "Bearer " + buyerA.token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].id", Matchers.hasItem(orderId)));
		mockMvc.perform(get("/api/v1/orders").header("Authorization", "Bearer " + buyerB.token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].id", Matchers.not(Matchers.hasItem(orderId))));
	}

	@Test
	void partnerDirectory_listsOnlyApprovedPartners_excludingSelf() throws Exception {
		String adminToken = adminToken();
		Actor approvedPartner = approvedActor(adminToken, "DELIVERY_PARTNER");
		Actor pendingPartner = registeredActor("DELIVERY_PARTNER");
		Actor buyer = approvedActor(adminToken, "STANDARD_FABRICATOR");

		mockMvc.perform(get("/api/v1/partners").header("Authorization", "Bearer " + buyer.token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].id", Matchers.hasItem(approvedPartner.organizationId)))
				.andExpect(jsonPath("$[*].id", Matchers.not(Matchers.hasItem(pendingPartner.organizationId))))
				.andExpect(jsonPath("$[*].id", Matchers.not(Matchers.hasItem(buyer.organizationId))));

		mockMvc.perform(get("/api/v1/partners")
				.header("Authorization", "Bearer " + approvedPartner.token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].id",
						Matchers.not(Matchers.hasItem(approvedPartner.organizationId))));
	}

	// --- helpers ------------------------------------------------------------

	private record Actor(String token, String organizationId) {
	}

	private Actor approvedActor(String adminToken, String type) throws Exception {
		Actor actor = registeredActor(type);
		mockMvc.perform(post("/api/v1/admin/organizations/{id}/approve", actor.organizationId)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk());
		return actor;
	}

	private Actor registeredActor(String type) throws Exception {
		String email = "user-" + suffix() + "@fabricator.example";
		String taxNumber = "TAX-" + suffix().toUpperCase();
		MvcResult result = mockMvc.perform(post("/api/v1/auth/register-company")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"company", Map.of(
								"name", "Org " + taxNumber,
								"taxNumber", taxNumber,
								"licenseNumber", "LIC-" + taxNumber,
								"type", type),
						"admin", Map.of(
								"email", email,
								"password", PASSWORD,
								"firstName", "Demo",
								"lastName", "User")))))
				.andExpect(status().isCreated())
				.andReturn();
		String organizationId = objectMapper.readTree(result.getResponse().getContentAsString())
				.get("organizationId").asText();
		return new Actor(login(email, PASSWORD), organizationId);
	}

	private String placeOrder(String token, String partnerId, String variantId, int quantity)
			throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/orders")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(orderJson(partnerId, variantId, quantity)))
				.andExpect(status().isCreated())
				.andReturn();
		return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
	}

	private String orderJson(String partnerId, String variantId, int quantity) {
		return objectMapper.writeValueAsString(Map.of(
				"deliveryPartnerId", partnerId,
				"items", List.of(Map.of("variantId", variantId, "quantity", quantity))));
	}

	private long internalOrganizationId(String publicId) {
		return organizationRepository.findByPublicId(UUID.fromString(publicId)).orElseThrow().getId();
	}

	private String adminToken() throws Exception {
		return login(ADMIN_EMAIL, ADMIN_PASSWORD);
	}

	private String login(String email, String password) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
				.andExpect(status().isOk())
				.andReturn();
		return objectMapper.readTree(result.getResponse().getContentAsString())
				.get("accessToken").asText();
	}

	private String createProductWithCategory(String adminToken) throws Exception {
		return createProduct(adminToken, createCategory(adminToken), true);
	}

	private String createCategory(String adminToken) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/admin/catalog/categories")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"name", "Category " + suffix(),
						"description", "Order-flow test category",
						"coordinatorEmail", "coordinator@exportapp.local"))))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private String createProduct(String adminToken, String categoryId, boolean active)
			throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/admin/catalog/products")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"categoryId", categoryId,
						"name", "Product " + suffix(),
						"isActive", active))))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private String addVariant(String adminToken, String productId, int widthMm, int heightMm,
			int thicknessMm, String finish, long priceCents) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/admin/catalog/products/{id}/variants", productId)
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"widthMm", widthMm,
						"heightMm", heightMm,
						"thicknessMm", thicknessMm,
						"finish", finish,
						"basePriceCents", priceCents,
						"currency", "USD"))))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private String addVariantWithCurrency(String adminToken, String productId, String currency)
			throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/admin/catalog/products/{id}/variants", productId)
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"widthMm", 3200,
						"heightMm", 1600,
						"thicknessMm", 20,
						"finish", "POLISHED",
						"basePriceCents", 10000,
						"currency", currency))))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private String readId(MvcResult result) throws Exception {
		return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
	}

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

}
