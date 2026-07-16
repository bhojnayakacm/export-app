package com.exportapp.api.config;

import com.exportapp.api.common.security.JwtClaims;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Stateless, 401-by-default HTTP security. Authentication is a signed HS256
 * JWT validated by Spring's OAuth2 resource-server support; the token's claims
 * ({@code uid}, {@code org}, {@code role}, {@code org_type}) are the sole
 * source of tenant identity per request — no session, no per-request DB hit.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig {

	private static final String[] PUBLIC_ENDPOINTS = {
			"/api/v1/ping",
			"/actuator/health/**",
			"/actuator/info",
			"/v3/api-docs/**",
			"/swagger-ui/**",
			"/swagger-ui.html"
	};

	@Bean
	SecurityFilterChain apiSecurityFilterChain(HttpSecurity http,
			JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
		http
				.csrf(csrf -> csrf.disable())
				.cors(Customizer.withDefaults())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(PUBLIC_ENDPOINTS).permitAll()
						.requestMatchers(HttpMethod.POST, "/api/v1/auth/register-company", "/api/v1/auth/login")
						.permitAll()
						.anyRequest().authenticated())
				.oauth2ResourceServer(oauth2 -> oauth2
						.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)));
		return http.build();
	}

	/**
	 * Grants {@code ROLE_<role>} and {@code ORG_TYPE_<type>} authorities from the
	 * token so endpoints can restrict by either dimension (e.g.
	 * {@code @PreAuthorize("hasAuthority('ORG_TYPE_EXPORTER')")}).
	 */
	@Bean
	JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(jwt -> {
			List<GrantedAuthority> authorities = new ArrayList<>();
			String role = jwt.getClaimAsString(JwtClaims.ROLE);
			String organizationType = jwt.getClaimAsString(JwtClaims.ORGANIZATION_TYPE);
			if (role != null) {
				authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
			}
			if (organizationType != null) {
				authorities.add(new SimpleGrantedAuthority("ORG_TYPE_" + organizationType));
			}
			return authorities;
		});
		return converter;
	}

	@Bean
	JwtDecoder jwtDecoder(AppProperties properties) {
		return NimbusJwtDecoder.withSecretKey(secretKey(properties))
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
	}

	@Bean
	JwtEncoder jwtEncoder(AppProperties properties) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey(properties)));
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		// Delegating encoder ({bcrypt} prefix) keeps hash-algorithm migration open.
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(AppProperties properties) {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOrigins(properties.cors().allowedOrigins());
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
		config.setMaxAge(3600L);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", config);
		return source;
	}

	private static SecretKey secretKey(AppProperties properties) {
		byte[] keyBytes = Base64.getDecoder().decode(properties.security().jwt().secret());
		if (keyBytes.length < 32) {
			throw new IllegalStateException(
					"app.security.jwt.secret must be base64 for at least 32 bytes of key material");
		}
		return new SecretKeySpec(keyBytes, "HmacSHA256");
	}

}
