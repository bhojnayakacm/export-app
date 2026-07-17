package com.exportapp.api.config;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code app.*} configuration namespace (see application.yaml).
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Cors cors, Security security, Bootstrap bootstrap, Orders orders) {

	public record Orders(BigDecimal partnerMarginRatePercent) {
	}

	public record Cors(List<String> allowedOrigins) {
	}

	public record Security(Jwt jwt) {

		public record Jwt(String secret, Duration ttl) {
		}
	}

	public record Bootstrap(String adminEmail, String adminPassword, String organizationName) {
	}

}
