package com.exportapp.api.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.exportapp.api.TestcontainersConfiguration;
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
 * Approval queue: the bootstrapped EXPORTER admin vets pending organizations;
 * decisions take effect for the affected users without re-login.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AdminApprovalFlowIntegrationTest {

	private static final String ADMIN_EMAIL = "admin@exportapp.local";
	private static final String ADMIN_PASSWORD = "exportapp-admin-dev-1";
	private static final String FABRICATOR_PASSWORD = "correct-horse-42";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void bootstrappedExporterAdmin_canLogIn() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(
						Map.of("email", ADMIN_EMAIL, "password", ADMIN_PASSWORD))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.organization.type").value("EXPORTER"))
				.andExpect(jsonPath("$.organization.status").value("APPROVED"));
	}

	@Test
	void pendingOrganization_appearsInQueue_andCanBeApproved() throws Exception {
		String email = uniqueEmail();
		String organizationId = registerFabricator(email, uniqueTaxNumber());
		String adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);

		mockMvc.perform(get("/api/v1/admin/organizations").param("status", "PENDING")
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].id", Matchers.hasItem(organizationId)));

		mockMvc.perform(post("/api/v1/admin/organizations/{id}/approve", organizationId)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("APPROVED"));

		// Decision is effective for the fabricator immediately, without re-login.
		String fabricatorToken = login(email, FABRICATOR_PASSWORD);
		mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + fabricatorToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.organization.status").value("APPROVED"));
	}

	@Test
	void approvingTwice_isRejectedWith409() throws Exception {
		String organizationId = registerFabricator(uniqueEmail(), uniqueTaxNumber());
		String adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);

		mockMvc.perform(post("/api/v1/admin/organizations/{id}/approve", organizationId)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/admin/organizations/{id}/approve", organizationId)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isConflict());
	}

	@Test
	void rejecting_movesOrganizationToRejected() throws Exception {
		String organizationId = registerFabricator(uniqueEmail(), uniqueTaxNumber());
		String adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);

		mockMvc.perform(post("/api/v1/admin/organizations/{id}/reject", organizationId)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("REJECTED"));
	}

	@Test
	void unknownOrganization_returns404() throws Exception {
		String adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);
		mockMvc.perform(post("/api/v1/admin/organizations/{id}/approve", UUID.randomUUID())
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isNotFound());
	}

	@Test
	void nonExporterUsers_cannotAccessTheQueue() throws Exception {
		String email = uniqueEmail();
		registerFabricator(email, uniqueTaxNumber());
		String fabricatorToken = login(email, FABRICATOR_PASSWORD);

		mockMvc.perform(get("/api/v1/admin/organizations")
				.header("Authorization", "Bearer " + fabricatorToken))
				.andExpect(status().isForbidden());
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

	private static String uniqueEmail() {
		return "owner-" + UUID.randomUUID().toString().substring(0, 8) + "@fabricator.example";
	}

	private static String uniqueTaxNumber() {
		return "TAX-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
	}

}
