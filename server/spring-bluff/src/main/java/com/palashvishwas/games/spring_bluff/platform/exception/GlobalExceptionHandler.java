package com.palashvishwas.games.spring_bluff.platform.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
	private static final String GENERIC_ERROR = "Something went wrong";

	private final Environment environment;

	public GlobalExceptionHandler(Environment environment) {
		this.environment = environment;
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleMissing(NoResourceFoundException ex, HttpServletRequest request) {
		return error(HttpStatus.NOT_FOUND, "Resource not found", request);
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ApiErrorResponse> handleConflict(ConflictException ex, HttpServletRequest request) {
		return error(HttpStatus.CONFLICT, safeClientMessage(ex.getMessage()), request);
	}

	@ExceptionHandler(UnauthorizedException.class)
	public ResponseEntity<ApiErrorResponse> handleUnauthorized(UnauthorizedException ex, HttpServletRequest request) {
		return error(HttpStatus.UNAUTHORIZED, safeClientMessage(ex.getMessage()), request);
	}

	@ExceptionHandler(ForbiddenException.class)
	public ResponseEntity<ApiErrorResponse> handleForbidden(ForbiddenException ex, HttpServletRequest request) {
		return error(HttpStatus.FORBIDDEN, safeClientMessage(ex.getMessage()), request);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
		return error(HttpStatus.FORBIDDEN, "Access denied", request);
	}

	@ExceptionHandler(NotFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleNotFound(NotFoundException ex, HttpServletRequest request) {
		return error(HttpStatus.NOT_FOUND, safeClientMessage(ex.getMessage()), request);
	}

	@ExceptionHandler(ValidationException.class)
	public ResponseEntity<ApiErrorResponse> handleValidation(ValidationException ex, HttpServletRequest request) {
		return error(HttpStatus.BAD_REQUEST, safeClientMessage(ex.getMessage()), request);
	}

	@ExceptionHandler(DataAccessException.class)
	public ResponseEntity<ApiErrorResponse> handleDataAccess(DataAccessException ex, HttpServletRequest request) {
		log.error("Database error on {}", request.getRequestURI(), ex);
		return error(HttpStatus.INTERNAL_SERVER_ERROR, GENERIC_ERROR, request);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Unhandled error on {}", request.getRequestURI(), ex);
		return error(HttpStatus.INTERNAL_SERVER_ERROR, unexpectedMessage(ex), request);
	}

	/** Technical details stay off the wire in prod; domain handlers keep their own messages. */
	private String unexpectedMessage(Exception ex) {
		if (isProduction()) {
			return GENERIC_ERROR;
		}
		return safeClientMessage(ex.getMessage());
	}

	private boolean isProduction() {
		return environment.matchesProfiles("prod");
	}

	private static String safeClientMessage(String message) {
		return message == null || message.isBlank() ? GENERIC_ERROR : message;
	}

	private static ResponseEntity<ApiErrorResponse> error(
			HttpStatus status,
			String message,
			HttpServletRequest request) {
		return ResponseEntity.status(status).body(new ApiErrorResponse(
				status.value(),
				status.getReasonPhrase(),
				message,
				request.getRequestURI()));
	}
}
