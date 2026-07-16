package com.exportapp.api.common.error;

/**
 * The addressed resource does not exist (or is not visible to the caller).
 * Mapped to a 404 problem detail.
 */
public class ResourceNotFoundException extends RuntimeException {

	public ResourceNotFoundException(String message) {
		super(message);
	}

}
