package com.exportapp.api.identity.token;

import com.exportapp.api.common.security.JwtClaims;
import com.exportapp.api.config.AppProperties;
import com.exportapp.api.identity.User;
import java.time.Duration;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Issues the platform's stateless access tokens. Every token carries the user
 * id AND the organization id — tenant isolation is enforced from these signed
 * claims on each request, with no per-request database lookup.
 */
@Service
public class JwtService {

	static final String ISSUER = "exportapp-api";

	private final JwtEncoder jwtEncoder;
	private final Duration ttl;

	public JwtService(JwtEncoder jwtEncoder, AppProperties properties) {
		this.jwtEncoder = jwtEncoder;
		this.ttl = properties.security().jwt().ttl();
	}

	public IssuedToken issue(User user) {
		Instant now = Instant.now();
		Instant expiresAt = now.plus(ttl);
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(ISSUER)
				.subject(user.getPublicId().toString())
				.issuedAt(now)
				.expiresAt(expiresAt)
				.claim(JwtClaims.USER_ID, user.getId())
				.claim(JwtClaims.ORGANIZATION_ID, user.getOrganization().getId())
				.claim(JwtClaims.ROLE, user.getRole().name())
				.claim(JwtClaims.ORGANIZATION_TYPE, user.getOrganization().getType().name())
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new IssuedToken(token, expiresAt);
	}

	public record IssuedToken(String value, Instant expiresAt) {
	}

}
