package com.exportapp.api.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.exportapp.api.TestcontainersConfiguration;
import com.exportapp.api.common.security.JwtClaims;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end auth flow against a real PostgreSQL (Testcontainers): company
 * registration, credential login, tenant-aware token claims and /me access.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthFlowIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private OrganizationRepository organizationRepository;

	@Autowired
	private JwtDecoder jwtDecoder;

	@Test
	void registeringACompany_createsPendingOrganizationAndOrgAdmin() throws Exception {
		String email = uniqueEmail();
		String taxNumber = uniqueTaxNumber();

		mockMvc.perform(post("/api/v1/auth/register-company")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(registrationPayload(email, taxNumber))))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.organizationId").isNotEmpty())
				.andExpect(jsonPath("$.status").value("PENDING"));

		User admin = userRepository.findWithOrganizationByEmail(email).orElseThrow();
		assertThat(admin.getRole()).isEqualTo(UserRole.ORG_ADMIN);
		assertThat(admin.getPasswordHash()).startsWith("{bcrypt}").isNotEqualTo("correct-horse-42");
		assertThat(admin.getOrganization().getStatus()).isEqualTo(OrganizationStatus.PENDING);
		assertThat(admin.getOrganization().getType()).isEqualTo(OrganizationType.STANDARD_FABRICATOR);
		assertThat(admin.getOrganization().getTaxNumber()).isEqualTo(taxNumber);
	}

	@Test
	void registeringWithKnownEmail_isRejectedWith409() throws Exception {
		String email = uniqueEmail();
		register(email, uniqueTaxNumber());

		mockMvc.perform(post("/api/v1/auth/register-company")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(registrationPayload(email, uniqueTaxNumber()))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.field").value("email"));
	}

	@Test
	void registeringWithKnownTaxNumber_isRejectedWith409() throws Exception {
		String taxNumber = uniqueTaxNumber();
		register(uniqueEmail(), taxNumber);

		mockMvc.perform(post("/api/v1/auth/register-company")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(registrationPayload(uniqueEmail(), taxNumber))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.field").value("taxNumber"));
	}

	@Test
	void exporterType_cannotBeSelfRegistered() throws Exception {
		Map<String, Object> payload = registrationPayload(uniqueEmail(), uniqueTaxNumber());
		@SuppressWarnings("unchecked")
		Map<String, Object> company = (Map<String, Object>) payload.get("company");
		company.put("type", "EXPORTER");

		mockMvc.perform(post("/api/v1/auth/register-company")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(payload)))
				.andExpect(status().isBadRequest());
	}

	@Test
	void invalidRegistration_isRejectedWith400() throws Exception {
		Map<String, Object> payload = registrationPayload("not-an-email", uniqueTaxNumber());
		@SuppressWarnings("unchecked")
		Map<String, Object> admin = (Map<String, Object>) payload.get("admin");
		admin.put("password", "short");

		mockMvc.perform(post("/api/v1/auth/register-company")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(payload)))
				.andExpect(status().isBadRequest());
	}

	@Test
	void login_returnsTenantAwareToken() throws Exception {
		String email = uniqueEmail();
		register(email, uniqueTaxNumber());

		MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"email", email,
						"password", "correct-horse-42"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.user.email").value(email))
				.andExpect(jsonPath("$.organization.status").value("PENDING"))
				.andReturn();

		JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
		Jwt jwt = jwtDecoder.decode(body.get("accessToken").asText());

		User user = userRepository.findWithOrganizationByEmail(email).orElseThrow();
		assertThat(((Number) jwt.getClaim(JwtClaims.USER_ID)).longValue()).isEqualTo(user.getId());
		assertThat(((Number) jwt.getClaim(JwtClaims.ORGANIZATION_ID)).longValue())
				.isEqualTo(user.getOrganization().getId());
		assertThat(jwt.getClaimAsString(JwtClaims.ROLE)).isEqualTo("ORG_ADMIN");
		assertThat(jwt.getClaimAsString(JwtClaims.ORGANIZATION_TYPE)).isEqualTo("STANDARD_FABRICATOR");
		assertThat(jwt.getSubject()).isEqualTo(user.getPublicId().toString());
	}

	@Test
	void login_withWrongPassword_isRejectedWith401() throws Exception {
		String email = uniqueEmail();
		register(email, uniqueTaxNumber());

		mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"email", email,
						"password", "wrong-password-42"))))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void login_withUnknownEmail_isRejectedWith401() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"email", uniqueEmail(),
						"password", "whatever-password-42"))))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void me_requiresAValidToken() throws Exception {
		mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
	}

	@Test
	void me_returnsUserAndOrganizationOfTheToken() throws Exception {
		String email = uniqueEmail();
		register(email, uniqueTaxNumber());
		String accessToken = login(email);

		User user = userRepository.findWithOrganizationByEmail(email).orElseThrow();
		mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user.email").value(email))
				.andExpect(jsonPath("$.organization.id")
						.value(user.getOrganization().getPublicId().toString()))
				.andExpect(jsonPath("$.organization.type").value("STANDARD_FABRICATOR"));
	}

	private void register(String email, String taxNumber) throws Exception {
		mockMvc.perform(post("/api/v1/auth/register-company")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(registrationPayload(email, taxNumber))))
				.andExpect(status().isCreated());
	}

	private String login(String email) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of(
						"email", email,
						"password", "correct-horse-42"))))
				.andExpect(status().isOk())
				.andReturn();
		return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
	}

	private Map<String, Object> registrationPayload(String email, String taxNumber) {
		return Map.of(
				"company", new java.util.HashMap<>(Map.of(
						"name", "Stoneworks Fabrication GmbH",
						"taxNumber", taxNumber,
						"licenseNumber", "LIC-" + taxNumber,
						"type", "STANDARD_FABRICATOR")),
				"admin", new java.util.HashMap<>(Map.of(
						"email", email,
						"password", "correct-horse-42",
						"firstName", "Alex",
						"lastName", "Mason")));
	}

	private static String uniqueEmail() {
		return "owner-" + UUID.randomUUID().toString().substring(0, 8) + "@fabricator.example";
	}

	private static String uniqueTaxNumber() {
		return "TAX-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
	}

}
