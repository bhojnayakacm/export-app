package com.exportapp.api.identity.web.dto;

import com.exportapp.api.identity.User;
import com.exportapp.api.identity.UserRole;
import java.util.UUID;

public record UserSummary(UUID id, String email, String firstName, String lastName, UserRole role) {

	public static UserSummary from(User user) {
		return new UserSummary(user.getPublicId(), user.getEmail(), user.getFirstName(),
				user.getLastName(), user.getRole());
	}

}
