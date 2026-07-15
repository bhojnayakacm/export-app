package com.exportapp.api.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed view of the {@code app.*} configuration namespace (see application.yaml).
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Cors cors) {

	public record Cors(List<String> allowedOrigins) {
	}

}
