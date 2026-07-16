package com.exportapp.api.common.error;

/**
 * The request is well-formed but conflicts with the resource's current state
 * (e.g. approving an organization that is not pending). Mapped to a 409.
 */
public class InvalidStateException extends RuntimeException {

	public InvalidStateException(String message) {
		super(message);
	}

}
