package com.exportapp.api.identity;

import com.exportapp.api.config.AppProperties;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the EXPORTER (platform) organization and its first ORG_ADMIN at
 * startup when absent. EXPORTER cannot be self-registered, so without this
 * bootstrap the admin approval queue would be unreachable.
 */
@Component
class IdentityBootstrap implements ApplicationRunner {

	/** Sentinel tax/license value; also guards idempotency via its unique constraint. */
	static final String PLATFORM_TAX_NUMBER = "PLATFORM-INTERNAL";

	private static final Logger log = LoggerFactory.getLogger(IdentityBootstrap.class);

	private final OrganizationRepository organizationRepository;
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final AppProperties properties;

	IdentityBootstrap(OrganizationRepository organizationRepository, UserRepository userRepository,
			PasswordEncoder passwordEncoder, AppProperties properties) {
		this.organizationRepository = organizationRepository;
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.properties = properties;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (organizationRepository.existsByTaxNumber(PLATFORM_TAX_NUMBER)) {
			return;
		}
		Organization exporter = new Organization(properties.bootstrap().organizationName(),
				PLATFORM_TAX_NUMBER, PLATFORM_TAX_NUMBER, OrganizationType.EXPORTER);
		exporter.approve();
		organizationRepository.save(exporter);

		String email = properties.bootstrap().adminEmail().trim().toLowerCase(Locale.ROOT);
		userRepository.save(new User(exporter, email,
				passwordEncoder.encode(properties.bootstrap().adminPassword()),
				"Platform", "Admin", UserRole.ORG_ADMIN));
		log.warn("Bootstrapped platform organization '{}' with admin '{}'. "
				+ "Override BOOTSTRAP_ADMIN_PASSWORD outside local development.",
				exporter.getName(), email);
	}

}
