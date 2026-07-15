package com.exportapp.api.common.web;

import java.time.Instant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Unauthenticated liveness endpoint used to verify end-to-end wiring
 * (routing, security chain, JSON serialization) without touching the database.
 */
@RestController
@RequestMapping("/api/v1")
class PingController {

	record PongResponse(String status, String service, Instant timestamp) {
	}

	@GetMapping("/ping")
	PongResponse ping() {
		return new PongResponse("ok", "exportapp-api", Instant.now());
	}

}
