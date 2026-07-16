package com.exportapp.api.common.error;

/**
 * A uniqueness rule was violated for a specific request field. Mapped to a 409
 * problem detail carrying the offending field name so clients can attach the
 * error to the right input.
 */
public class DuplicateFieldException extends RuntimeException {

	private final String field;

	public DuplicateFieldException(String field, String message) {
		super(message);
		this.field = field;
	}

	public String field() {
		return field;
	}

}
