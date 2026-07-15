package com.exportapp.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI metadata. The generated document at /v3/api-docs is the API contract of
 * record: the frontend generates its TypeScript types from it (npm run gen:api).
 */
@Configuration
class OpenApiConfig {

	@Bean
	OpenAPI exportAppOpenApi() {
		return new OpenAPI().info(new Info()
				.title("ExportApp Platform API")
				.description("Direct-from-manufacturer B2B platform for quartz, tiles and natural stone.")
				.version("v1"));
	}

}
