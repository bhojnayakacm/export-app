package com.exportapp.api.identity;

import com.exportapp.api.common.error.AuthenticationFailedException;
import com.exportapp.api.common.error.DuplicateFieldException;
import com.exportapp.api.common.security.AuthenticatedPrincipal;
import com.exportapp.api.identity.token.JwtService;
import com.exportapp.api.identity.web.dto.AuthTokenResponse;
import com.exportapp.api.identity.web.dto.LoginRequest;
import com.exportapp.api.identity.web.dto.MeResponse;
import com.exportapp.api.identity.web.dto.OrganizationSummary;
import com.exportapp.api.identity.web.dto.RegisterCompanyRequest;
import com.exportapp.api.identity.web.dto.RegisterCompanyResponse;
import com.exportapp.api.identity.web.dto.UserSummary;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private static final Logger log = LoggerFactory.getLogger(AuthService.class);
	private static final String INVALID_CREDENTIALS = "Invalid e-mail or password.";

	private final OrganizationRepository organizationRepository;
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;

	/**
	 * Hash compared against when the e-mail is unknown, so login latency does not
	 * reveal whether an account exists.
	 */
	private final String unknownUserPasswordHash;

	AuthService(OrganizationRepository organizationRepository, UserRepository userRepository,
			PasswordEncoder passwordEncoder, JwtService jwtService) {
		this.organizationRepository = organizationRepository;
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.unknownUserPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
	}

	@Transactional
	public RegisterCompanyResponse registerCompany(RegisterCompanyRequest request) {
		String email = normalizeEmail(request.admin().email());
		String taxNumber = request.company().taxNumber().trim();

		if (userRepository.existsByEmail(email)) {
			throw new DuplicateFieldException("email", "An account with this e-mail already exists.");
		}
		if (organizationRepository.existsByTaxNumber(taxNumber)) {
			throw new DuplicateFieldException("taxNumber",
					"An organization with this tax number is already registered.");
		}

		Organization organization = organizationRepository.save(new Organization(
				request.company().name().trim(),
				taxNumber,
				request.company().licenseNumber().trim(),
				request.company().type().toOrganizationType()));
		userRepository.save(new User(
				organization,
				email,
				passwordEncoder.encode(request.admin().password()),
				request.admin().firstName().trim(),
				request.admin().lastName().trim(),
				UserRole.ORG_ADMIN));

		log.info("Registered organization {} as {} (pending approval)", organization.getPublicId(),
				organization.getType());
		return new RegisterCompanyResponse(organization.getPublicId(), organization.getStatus());
	}

	@Transactional(readOnly = true)
	public AuthTokenResponse login(LoginRequest request) {
		Optional<User> user = userRepository.findWithOrganizationByEmail(normalizeEmail(request.email()));
		// Always run the (deliberately slow) hash comparison, even for unknown
		// e-mails, to keep response timing uniform.
		String hashToCheck = user.map(User::getPasswordHash).orElse(unknownUserPasswordHash);
		if (!passwordEncoder.matches(request.password(), hashToCheck) || user.isEmpty()) {
			throw new AuthenticationFailedException(INVALID_CREDENTIALS);
		}

		User authenticated = user.get();
		JwtService.IssuedToken token = jwtService.issue(authenticated);
		long expiresInSeconds = Duration.between(Instant.now(), token.expiresAt()).toSeconds();
		return new AuthTokenResponse(token.value(), "Bearer", expiresInSeconds,
				UserSummary.from(authenticated), OrganizationSummary.from(authenticated.getOrganization()));
	}

	@Transactional(readOnly = true)
	public MeResponse currentUser(AuthenticatedPrincipal principal) {
		User user = userRepository.findWithOrganizationById(principal.userId())
				.orElseThrow(() -> new AuthenticationFailedException("Account no longer exists."));
		return new MeResponse(UserSummary.from(user), OrganizationSummary.from(user.getOrganization()));
	}

	private static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

}
