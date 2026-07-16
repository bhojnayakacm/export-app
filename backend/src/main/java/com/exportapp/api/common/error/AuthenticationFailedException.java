package com.exportapp.api.common.error;

/**
 * Credentials could not be verified or the authenticated account no longer
 * exists. Always mapped to a 401 with a deliberately generic message — never
 * reveal whether the e-mail or the password was wrong.
 */
public class AuthenticationFailedException extends RuntimeException {

	public AuthenticationFailedException(String message) {
		super(message);
	}

}
