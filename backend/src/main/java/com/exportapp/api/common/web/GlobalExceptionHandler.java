package com.exportapp.api.common.web;

import com.exportapp.api.common.error.AuthenticationFailedException;
import com.exportapp.api.common.error.DuplicateFieldException;
import com.exportapp.api.common.error.InvalidStateException;
import com.exportapp.api.common.error.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps domain exceptions to RFC 9457 problem details. Framework-level errors
 * (validation, unreadable bodies, …) are already problem details via
 * {@code spring.mvc.problemdetails.enabled}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(DuplicateFieldException.class)
	ProblemDetail handleDuplicateField(DuplicateFieldException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
		problem.setTitle("Conflict");
		problem.setProperty("field", exception.field());
		return problem;
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	ProblemDetail handleResourceNotFound(ResourceNotFoundException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
		problem.setTitle("Not Found");
		return problem;
	}

	@ExceptionHandler(InvalidStateException.class)
	ProblemDetail handleInvalidState(InvalidStateException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
		problem.setTitle("Conflict");
		return problem;
	}

	@ExceptionHandler(AuthenticationFailedException.class)
	ProblemDetail handleAuthenticationFailed(AuthenticationFailedException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, exception.getMessage());
		problem.setTitle("Unauthorized");
		return problem;
	}

	/**
	 * Safety net for unique-constraint races that slip past the service-layer
	 * pre-checks (two concurrent registrations of the same e-mail).
	 */
	@ExceptionHandler(DataIntegrityViolationException.class)
	ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException exception) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"The submitted data conflicts with an existing record.");
		problem.setTitle("Conflict");
		return problem;
	}

}
