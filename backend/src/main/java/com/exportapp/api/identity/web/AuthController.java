package com.exportapp.api.identity.web;

import com.exportapp.api.common.security.AuthenticatedPrincipal;
import com.exportapp.api.identity.AuthService;
import com.exportapp.api.identity.web.dto.AuthTokenResponse;
import com.exportapp.api.identity.web.dto.LoginRequest;
import com.exportapp.api.identity.web.dto.MeResponse;
import com.exportapp.api.identity.web.dto.RegisterCompanyRequest;
import com.exportapp.api.identity.web.dto.RegisterCompanyResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth", description = "Company registration and stateless, tenant-aware JWT authentication")
class AuthController {

	private final AuthService authService;

	AuthController(AuthService authService) {
		this.authService = authService;
	}

	@Operation(summary = "Register a company (PENDING) together with its initial org-admin user")
	@PostMapping("/register-company")
	@ResponseStatus(HttpStatus.CREATED)
	RegisterCompanyResponse registerCompany(@Valid @RequestBody RegisterCompanyRequest request) {
		return authService.registerCompany(request);
	}

	@Operation(summary = "Exchange credentials for a JWT carrying user and organization identity")
	@PostMapping("/login")
	AuthTokenResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@Operation(summary = "Current authenticated user with their organization")
	@GetMapping("/me")
	MeResponse me(@AuthenticationPrincipal Jwt jwt) {
		return authService.currentUser(AuthenticatedPrincipal.from(jwt));
	}

}
