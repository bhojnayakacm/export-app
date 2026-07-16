package com.exportapp.api.identity.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminUserDetails(
		@NotBlank @Email @Size(max = 254) String email,
		// Upper bound 72: bytes beyond that are ignored by bcrypt.
		@NotBlank @Size(min = 10, max = 72) String password,
		@NotBlank @Size(max = 100) String firstName,
		@NotBlank @Size(max = 100) String lastName) {
}
