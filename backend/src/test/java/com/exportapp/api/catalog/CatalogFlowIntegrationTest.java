package com.exportapp.api.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.exportapp.api.TestcontainersConfiguration;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Catalog CRUD + the tenant-aware pricing rule: everyone browses, only
 * APPROVED organizations (and exporter staff) see prices; approval takes
 * effect without re-login. Also proves mm→inch derivation matches between the
 * API layer and the database's generated columns.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CatalogFlowIntegrationTest {

	private static final String ADMIN_EMAIL = "admin@exportapp.local";
	private static final String ADMIN_PASSWORD = "exportapp-admin-dev-1";
	private static final String FABRICATOR_PASSWORD = "correct-horse-42";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void exporter_managesCatalog_andDuplicatesAreRejected() throws Exception {
		String adminToken = adminToken();
		String categoryId = createCategory(adminToken, "Quartz " + suffix());

		// Duplicate category name → 409 with the offending field.
		mockMvc.perform(post("/api/v1/admin/catalog/categories")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(categoryPayload(categoryName(categoryId, adminToken)))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.field").value("name"));

		String productId = createProduct(adminToken, categoryId, "Calacatta " + suffix());
		addVariant(adminToken, productId, 3200, 1600, 20, "POLISHED", 45000);

		// Same dimensions+finish again → 409.
		mockMvc.perform(post("/api/v1/admin/catalog/products/{id}/variants", productId)
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(variantPayload(3200, 1600, 20, "POLISHED", 99000))))
				.andExpect(status().isConflict());

		// Different finish is a new variant.
		addVariant(adminToken, productId, 3200, 1600, 20, "MATT", 42000);
	}

	@Test
	void pendingOrganizations_browseWithoutPrices_untilApproved() throws Exception {
		String adminToken = adminToken();
		String categoryId = createCategory(adminToken, "Marble " + suffix());
		String productId = createProduct(adminToken, categoryId, "Statuario " + suffix());
		addVariant(adminToken, productId, 3000, 1500, 30, "HONED", 61000);

		String email = uniqueEmail();
		String organizationId = registerFabricator(email, uniqueTaxNumber());
		String fabricatorToken = login(email, FABRICATOR_PASSWORD);

		// PENDING: browsing works, prices are stripped everywhere.
		mockMvc.perform(get("/api/v1/catalog/products")
				.param("categoryId", categoryId)
				.header("Authorization", "Bearer " + fabricatorToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.pricingVisible").value(false))
				.andExpect(jsonPath("$.items[0].fromPrice").doesNotExist());
		mockMvc.perform(get("/api/v1/catalog/products/{id}", productId)
				.header("Authorization", "Bearer " + fabricatorToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.pricingVisible").value(false))
				.andExpect(jsonPath("$.variants[0].price").doesNotExist())
				.andExpect(jsonPath("$.variants[0].widthMm").value(3000));

		// Exporter staff always see prices.
		mockMvc.perform(get("/api/v1/catalog/products/{id}", productId)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.variants[0].price.amountCents").value(61000));

		// Approve → same fabricator token now sees prices (no re-login needed).
		mockMvc.perform(post("/api/v1/admin/organizations/{id}/approve", organizationId)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/v1/catalog/products/{id}", productId)
				.header("Authorization", "Bearer " + fabricatorToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.pricingVisible").value(true))
				.andExpect(jsonPath("$.variants[0].price.amountCents").value(61000))
				.andExpect(jsonPath("$.variants[0].price.currency").value("USD"));
	}

	@Test
	void inchColumns_matchApiDerivation_soUnitsCanNeverDrift() throws Exception {
		String adminToken = adminToken();
		String categoryId = createCategory(adminToken, "Granite " + suffix());
		String productId = createProduct(adminToken, categoryId, "Nero " + suffix());
		String variantId = addVariant(adminToken, productId, 3200, 1600, 20, "FLAMED", 38000);

		// API derives inches from mm in Java …
		mockMvc.perform(get("/api/v1/catalog/products/{id}", productId)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.variants[0].widthInches").value(125.98))
				.andExpect(jsonPath("$.variants[0].heightInches").value(62.99));

		// … and the database's GENERATED columns agree exactly.
		BigDecimal dbWidthInches = jdbcTemplate.queryForObject(
				"select width_inches from product_variants where public_id = ?",
				BigDecimal.class, UUID.fromString(variantId));
		assertThat(dbWidthInches).isEqualByComparingTo("125.98");
	}

	@Test
	void categoryList_neverLeaksCoordinatorRouting() throws Exception {
		String adminToken = adminToken();
		createCategory(adminToken, "Porcelain " + suffix());

		String email = uniqueEmail();
		registerFabricator(email, uniqueTaxNumber());
		String fabricatorToken = login(email, FABRICATOR_PASSWORD);

		mockMvc.perform(get("/api/v1/catalog/categories")
				.header("Authorization", "Bearer " + fabricatorToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].name").isNotEmpty())
				.andExpect(jsonPath("$[0].coordinatorEmail").doesNotExist());
	}

	@Test
	void nonExporters_cannotManageTheCatalog() throws Exception {
		String email = uniqueEmail();
		registerFabricator(email, uniqueTaxNumber());
		String fabricatorToken = login(email, FABRICATOR_PASSWORD);

		mockMvc.perform(post("/api/v1/admin/catalog/categories")
				.header("Authorization", "Bearer " + fabricatorToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(categoryPayload("Illegal " + suffix()))))
				.andExpect(status().isForbidden());
	}

	@Test
	void inactiveProducts_areHiddenFromBuyers_butVisibleToAdmin() throws Exception {
		String adminToken = adminToken();
		String categoryId = createCategory(adminToken, "Travertine " + suffix());
		createProduct(adminToken, categoryId, "Active " + suffix());
		String inactiveId = createProductWithPayload(adminToken, Map.of(
				"categoryId", categoryId,
				"name", "Hidden " + suffix(),
				"isActive", false));

		String email = uniqueEmail();
		registerFabricator(email, uniqueTaxNumber());
		String fabricatorToken = login(email, FABRICATOR_PASSWORD);

		mockMvc.perform(get("/api/v1/catalog/products").param("categoryId", categoryId)
				.header("Authorization", "Bearer " + fabricatorToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalItems").value(1));
		mockMvc.perform(get("/api/v1/catalog/products/{id}", inactiveId)
				.header("Authorization", "Bearer " + fabricatorToken))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/v1/admin/catalog/products").param("categoryId", categoryId)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalItems").value(2));
	}

	@Test
	void unknownProduct_returns404() throws Exception {
		mockMvc.perform(get("/api/v1/catalog/products/{id}", UUID.randomUUID())
				.header("Authorization", "Bearer " + adminToken()))
				.andExpect(status().isNotFound());
	}

	// --- helpers ------------------------------------------------------------

	private String adminToken() throws Exception {
		return login(ADMIN_EMAIL, ADMIN_PASSWORD);
	}

	private String createCategory(String token, String name) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/admin/catalog/categories")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(categoryPayload(name))))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private String categoryName(String categoryPublicId, String token) throws Exception {
		MvcResult result = mockMvc.perform(get("/api/v1/admin/catalog/categories")
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn();
		JsonNode categories = objectMapper.readTree(result.getResponse().getContentAsString());
		for (JsonNode category : categories) {
			if (category.get("id").asText().equals(categoryPublicId)) {
				return category.get("name").asText();
			}
		}
		throw new IllegalStateException("Category not found: " + categoryPublicId);
	}

	private String createProduct(String token, String categoryId, String name) throws Exception {
		return createProductWithPayload(token, Map.of(
				"categoryId", categoryId,
				"name", name,
				"baseImageUrl", "https://picsum.photos/seed/" + suffix() + "/800/600",
				"isActive", true));
	}

	private String createProductWithPayload(String token, Map<String, Object> payload) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/admin/catalog/products")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(payload)))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private String addVariant(String token, String productId, int widthMm, int heightMm, int thicknessMm,
			String finish, long priceCents) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/admin/catalog/products/{id}/variants", productId)
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper
						.writeValueAsString(variantPayload(widthMm, heightMm, thicknessMm, finish, priceCents))))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private static Map<String, Object> categoryPayload(String name) {
		return Map.of(
				"name", name,
				"description", "Test material category",
				"coordinatorEmail", "coordinator@exportapp.local");
	}

	private static Map<String, Object> variantPayload(int widthMm, int heightMm, int thicknessMm,
			String finish, long priceCents) {
		return Map.of(
				"widthMm", widthMm,
				"heightMm", heightMm,
				"thicknessMm", thicknessMm,
				"finish", finish,
				"basePriceCents", priceCents,
				"currency", "USD");
	}

	private String registerFabricator(String email, String taxNumber) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/auth/register-company")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"company", Map.of(
								"name", "Fabricator " + taxNumber,
								"taxNumber", taxNumber,
								"licenseNumber", "LIC-" + taxNumber,
								"type", "STANDARD_FABRICATOR"),
						"admin", Map.of(
								"email", email,
								"password", FABRICATOR_PASSWORD,
								"firstName", "Alex",
								"lastName", "Mason")))))
				.andExpect(status().isCreated())
				.andReturn();
		return objectMapper.readTree(result.getResponse().getContentAsString())
				.get("organizationId").asText();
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

	private String readId(MvcResult result) throws Exception {
		return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
	}

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

	private static String uniqueEmail() {
		return "buyer-" + UUID.randomUUID().toString().substring(0, 8) + "@fabricator.example";
	}

	private static String uniqueTaxNumber() {
		return "TAX-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
	}

}
