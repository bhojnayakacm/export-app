package com.exportapp.api.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.exportapp.api.TestcontainersConfiguration;
import com.exportapp.api.identity.OrganizationRepository;
import com.exportapp.api.ledger.LcLedgerEntry;
import com.exportapp.api.ledger.LcLedgerRepository;
import com.exportapp.api.ledger.LedgerEntryKind;
import com.exportapp.api.ledger.LedgerEntryType;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
 * Partner fulfilment console: the order state machine, the compensating
 * MARGIN_REVERSAL math on rejection, LC settlements, and role/tenant scoping.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PartnerFulfilmentIntegrationTest {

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
	void acceptAndDeliver_walksTheStateMachine_withoutTouchingTheLedger() throws Exception {
		Scenario scenario = scenario(45000);
		String orderId = placeOrder(scenario, 2); // total 90000, margin 13500

		patchStatus(scenario.partner.token, orderId, "IN_TRANSIT")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("IN_TRANSIT"));
		patchStatus(scenario.partner.token, orderId, "DELIVERED")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DELIVERED"));

		List<LcLedgerEntry> entries = ledgerEntries(scenario.partner);
		assertThat(entries).hasSize(1);
		assertThat(entries.getFirst().getEntryKind()).isEqualTo(LedgerEntryKind.MARGIN_CREDIT);
	}

	@Test
	void rejectedOrder_postsAnExactCompensatingReversal() throws Exception {
		Scenario scenario = scenario(45000);
		// Order 1 stays: margin 13500, balance 13500.
		placeOrder(scenario, 2);
		// Order 2 will be rejected: total 45000 → margin 6750, balance 20250.
		String rejectedOrderId = placeOrder(scenario, 1);

		patchStatus(scenario.partner.token, rejectedOrderId, "REJECTED_BY_PARTNER")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("REJECTED_BY_PARTNER"));

		List<LcLedgerEntry> entries = ledgerEntries(scenario.partner);
		assertThat(entries).hasSize(3);

		LcLedgerEntry credit = entries.get(1);
		LcLedgerEntry reversal = entries.get(2);
		assertThat(credit.getEntryKind()).isEqualTo(LedgerEntryKind.MARGIN_CREDIT);
		assertThat(credit.getAmountCents()).isEqualTo(6750);
		assertThat(credit.getBalanceSnapshotCents()).isEqualTo(20250);

		// The compensating entry: DEBIT of exactly the original margin, linked
		// to the original entry, restoring the pre-order balance.
		assertThat(reversal.getEntryType()).isEqualTo(LedgerEntryType.DEBIT);
		assertThat(reversal.getEntryKind()).isEqualTo(LedgerEntryKind.MARGIN_REVERSAL);
		assertThat(reversal.getAmountCents()).isEqualTo(6750);
		assertThat(reversal.getBalanceSnapshotCents()).isEqualTo(13500);
		assertThat(reversal.getReversalOfId()).isEqualTo(credit.getId());
		assertThat(reversal.getMarginRatePercent()).isEqualByComparingTo("15.00");
		assertThat(reversal.getDescription()).contains(rejectedOrderId);

		// The ledger keeps accumulating correctly after the reversal.
		placeOrder(scenario, 1);
		List<LcLedgerEntry> afterNextOrder = ledgerEntries(scenario.partner);
		assertThat(afterNextOrder.getLast().getBalanceSnapshotCents()).isEqualTo(20250);
	}

	@Test
	void illegalTransitions_areRejectedByTheStateMachine() throws Exception {
		Scenario scenario = scenario(10000);
		String orderId = placeOrder(scenario, 1);

		// Cannot deliver before accepting.
		patchStatus(scenario.partner.token, orderId, "DELIVERED").andExpect(status().isConflict());
		// Cannot move back to pending.
		patchStatus(scenario.partner.token, orderId, "PENDING_PARTNER_APPROVAL")
				.andExpect(status().isConflict());

		patchStatus(scenario.partner.token, orderId, "IN_TRANSIT").andExpect(status().isOk());
		// Cannot reject once in transit — so no reversal can ever double-post.
		patchStatus(scenario.partner.token, orderId, "REJECTED_BY_PARTNER")
				.andExpect(status().isConflict());

		assertThat(ledgerEntries(scenario.partner)).hasSize(1);
	}

	@Test
	void partnerEndpoints_areRoleAndTenantScoped() throws Exception {
		Scenario scenario = scenario(10000);
		String orderId = placeOrder(scenario, 1);

		// The buyer (a standard fabricator) lacks the partner authority.
		mockMvc.perform(get("/api/v1/partner/orders")
				.header("Authorization", "Bearer " + scenario.buyer.token))
				.andExpect(status().isForbidden());

		// Another delivery partner cannot touch the order.
		Actor otherPartner = approvedActor("DELIVERY_PARTNER");
		patchStatus(otherPartner.token, orderId, "IN_TRANSIT").andExpect(status().isNotFound());

		// The assigned partner sees the order with the buyer's name.
		mockMvc.perform(get("/api/v1/partner/orders")
				.header("Authorization", "Bearer " + scenario.partner.token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(orderId))
				.andExpect(jsonPath("$[0].buyerName").isNotEmpty())
				.andExpect(jsonPath("$[0].itemCount").value(1));
	}

	@Test
	void settlement_reducesTheBalance_andIsCappedAtTheOutstandingAmount() throws Exception {
		Scenario scenario = scenario(45000);
		placeOrder(scenario, 2); // margin 13500
		String adminToken = adminToken();

		mockMvc.perform(post("/api/v1/admin/ledgers/{id}/settle", scenario.partner.organizationId)
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"amountCents", 10000,
						"referenceNote", "Bank Transfer Ref 991"))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.entryKind").value("SETTLEMENT"))
				.andExpect(jsonPath("$.entryType").value("DEBIT"))
				.andExpect(jsonPath("$.amountCents").value(10000))
				.andExpect(jsonPath("$.balanceSnapshotCents").value(3500))
				.andExpect(jsonPath("$.referenceNote").value("Bank Transfer Ref 991"));

		// Settling more than the outstanding balance is refused.
		mockMvc.perform(post("/api/v1/admin/ledgers/{id}/settle", scenario.partner.organizationId)
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"amountCents", 3501,
						"referenceNote", "Overpay"))))
				.andExpect(status().isConflict());

		// Settling exactly to zero is fine.
		mockMvc.perform(post("/api/v1/admin/ledgers/{id}/settle", scenario.partner.organizationId)
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"amountCents", 3500,
						"referenceNote", "Bank Transfer Ref 992"))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.balanceSnapshotCents").value(0));

		// Non-exporters cannot settle.
		mockMvc.perform(post("/api/v1/admin/ledgers/{id}/settle", scenario.partner.organizationId)
				.header("Authorization", "Bearer " + scenario.partner.token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"amountCents", 1,
						"referenceNote", "Nope"))))
				.andExpect(status().isForbidden());
	}

	@Test
	void partnerStatement_showsBalanceAndNewestFirstEntries() throws Exception {
		Scenario scenario = scenario(45000);
		placeOrder(scenario, 2); // margin 13500
		String adminToken = adminToken();
		mockMvc.perform(post("/api/v1/admin/ledgers/{id}/settle", scenario.partner.organizationId)
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"amountCents", 500,
						"referenceNote", "Ref 1"))))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/v1/partner/ledger")
				.header("Authorization", "Bearer " + scenario.partner.token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.balanceCents").value(13000))
				.andExpect(jsonPath("$.currency").value("USD"))
				.andExpect(jsonPath("$.entries.length()").value(2))
				.andExpect(jsonPath("$.entries[0].entryKind").value("SETTLEMENT"))
				.andExpect(jsonPath("$.entries[1].entryKind").value("MARGIN_CREDIT"));

		// Buyers cannot read partner statements.
		mockMvc.perform(get("/api/v1/partner/ledger")
				.header("Authorization", "Bearer " + scenario.buyer.token))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminBalances_listEveryPartnerWithCurrentBalance() throws Exception {
		Scenario scenario = scenario(45000);
		placeOrder(scenario, 2); // margin 13500

		MvcResult result = mockMvc.perform(get("/api/v1/admin/ledgers")
				.header("Authorization", "Bearer " + adminToken()))
				.andExpect(status().isOk())
				.andReturn();
		var balances = objectMapper.readTree(result.getResponse().getContentAsString());
		boolean found = false;
		for (var row : balances) {
			if (row.get("partnerId").asText().equals(scenario.partner.organizationId)) {
				found = true;
				assertThat(row.get("balanceCents").asLong()).isEqualTo(13500);
				assertThat(row.get("currency").asText()).isEqualTo("USD");
			}
		}
		assertThat(found).isTrue();
	}

	// --- helpers ------------------------------------------------------------

	private record Actor(String token, String organizationId) {
	}

	private record Scenario(Actor buyer, Actor partner, String variantId) {
	}

	/** Approved buyer + approved partner + one variant at the given price. */
	private Scenario scenario(long priceCents) throws Exception {
		String adminToken = adminToken();
		String categoryId = createCategory(adminToken);
		String productId = createProduct(adminToken, categoryId);
		String variantId = addVariant(adminToken, productId, priceCents);
		return new Scenario(approvedActor("STANDARD_FABRICATOR"), approvedActor("DELIVERY_PARTNER"),
				variantId);
	}

	private String placeOrder(Scenario scenario, int quantity) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/orders")
				.header("Authorization", "Bearer " + scenario.buyer.token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"deliveryPartnerId", scenario.partner.organizationId,
						"items", List.of(Map.of(
								"variantId", scenario.variantId,
								"quantity", quantity))))))
				.andExpect(status().isCreated())
				.andReturn();
		return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
	}

	private org.springframework.test.web.servlet.ResultActions patchStatus(String token,
			String orderId, String status) throws Exception {
		return mockMvc.perform(patch("/api/v1/partner/orders/{id}/status", orderId)
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of("status", status))));
	}

	private List<LcLedgerEntry> ledgerEntries(Actor partner) {
		long internalId = organizationRepository
				.findByPublicId(UUID.fromString(partner.organizationId)).orElseThrow().getId();
		return ledgerRepository.findAllByDeliveryPartnerIdOrderByIdAsc(internalId);
	}

	private Actor approvedActor(String type) throws Exception {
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
		mockMvc.perform(post("/api/v1/admin/organizations/{id}/approve", organizationId)
				.header("Authorization", "Bearer " + adminToken()))
				.andExpect(status().isOk());
		return new Actor(login(email, PASSWORD), organizationId);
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

	private String createCategory(String adminToken) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/admin/catalog/categories")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"name", "Category " + suffix(),
						"description", "Fulfilment test category",
						"coordinatorEmail", "coordinator@exportapp.local"))))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private String createProduct(String adminToken, String categoryId) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/admin/catalog/products")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"categoryId", categoryId,
						"name", "Product " + suffix(),
						"isActive", true))))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private String addVariant(String adminToken, String productId, long priceCents)
			throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/admin/catalog/products/{id}/variants", productId)
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"widthMm", 3200,
						"heightMm", 1600,
						"thicknessMm", 20,
						"finish", "POLISHED",
						"basePriceCents", priceCents,
						"currency", "USD"))))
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
