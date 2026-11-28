package onon1101.lendingsystem.web.exception;

import jakarta.validation.ConstraintViolationException;
import onon1101.lendingsystem.application.idempotency.IdempotencyConflictException;
import onon1101.lendingsystem.application.idempotency.IdempotencyInProgressException;
import onon1101.lendingsystem.infrastructure.security.InvalidExternalIdException;
import onon1101.lendingsystem.web.response.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.reactive.resource.NoResourceFoundException;
import org.springframework.web.server.ServerWebInputException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiResponse<Void>> handleValidationException(
            MethodArgumentNotValidException exception) {
        return failure(HttpStatus.BAD_REQUEST, "Validation.InvalidRequest");
    }

    @ExceptionHandler(WebExchangeBindException.class)
    ResponseEntity<ApiResponse<Void>> handleWebExchangeValidationException(
            WebExchangeBindException exception) {
        return failure(HttpStatus.BAD_REQUEST, "Validation.InvalidRequest");
    }

    @ExceptionHandler(ServerWebInputException.class)
    ResponseEntity<ApiResponse<Void>> handleUnreadableMessageException(
            ServerWebInputException exception) {
        return failure(HttpStatus.BAD_REQUEST, "Request.MalformedBody");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiResponse<Void>> handleNoResourceFoundException(
            NoResourceFoundException exception) {
        return failure(HttpStatus.NOT_FOUND, "Resource.NotFound");
    }

    @ExceptionHandler(InvalidExternalIdException.class)
    ResponseEntity<ApiResponse<Void>> handleInvalidExternalId(
            InvalidExternalIdException exception) {
        return failure(HttpStatus.BAD_REQUEST, "INVALID_EXTERNAL_ID");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception exception) {
        LOGGER.error("Unhandled exception while processing request", exception);
        return failure(HttpStatus.INTERNAL_SERVER_ERROR, "System.InternalServerError");
    }

    @ExceptionHandler(DataAccessResourceFailureException.class)
    public ResponseEntity<ApiResponse<Void>> handleDatabaseUnavailable(
            DataAccessResourceFailureException exception) {
        return failure(HttpStatus.SERVICE_UNAVAILABLE, "Database.Unavailable");
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handleIdempotencyConfliect(
            IdempotencyConflictException exception) {
        return failure(HttpStatus.CONFLICT, "Idempotency.KeyReusedWithDifferentRequest");
    }

    @ExceptionHandler(IdempotencyInProgressException.class)
    public ResponseEntity<ApiResponse<Void>> handleIdempotencyInProgress(
            IdempotencyInProgressException exception) {
        return failure(HttpStatus.CONFLICT, "Idempotency.RequestInProgress");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
            ConstraintViolationException exception) {
        return failure(HttpStatus.BAD_REQUEST, "validation.InvalidRequest");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException exception) {
        return failure(HttpStatus.FORBIDDEN, "Authorization.AccessDenied");
    }

    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(
            org.springframework.security.core.AuthenticationException exception) {
        return failure(HttpStatus.UNAUTHORIZED, "Authentication.InvalidCredentials");
    }

    private ResponseEntity<ApiResponse<Void>> failure(HttpStatus status, String errorCode) {
        return ResponseEntity.status(status).body(ApiResponse.failure(status, errorCode));
    }
}
