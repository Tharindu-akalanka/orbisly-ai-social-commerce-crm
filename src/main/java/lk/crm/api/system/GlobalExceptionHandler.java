package lk.crm.api.system;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lk.crm.api.security.AuthenticationFailureException;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private final CrmMetrics metrics;

    public GlobalExceptionHandler(CrmMetrics metrics) {
        this.metrics = metrics;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> validation(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        metrics.httpError(HttpStatus.BAD_REQUEST.value());
        Map<String, String> fields = new LinkedHashMap<>();
        exception
                .getBindingResult()
                .getFieldErrors()
                .forEach(error -> fields.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return response(HttpStatus.BAD_REQUEST, "Validation failed", fields);
    }

    @ExceptionHandler(AuthenticationFailureException.class)
    public ResponseEntity<ApiErrorResponse> authenticationFailure(AuthenticationFailureException exception) {
        metrics.httpError(HttpStatus.UNAUTHORIZED.value());
        return response(HttpStatus.UNAUTHORIZED, "Unable to authenticate", Map.of());
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> accessDenied(
            org.springframework.security.access.AccessDeniedException exception) {
        metrics.httpError(HttpStatus.FORBIDDEN.value());
        return response(HttpStatus.FORBIDDEN, "You do not have permission to perform this action", Map.of());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> status(ResponseStatusException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.resolve(exception.getStatusCode().value());
        metrics.httpError(status == null ? HttpStatus.INTERNAL_SERVER_ERROR.value() : status.value());
        return response(
                status == null ? HttpStatus.INTERNAL_SERVER_ERROR : status,
                exception.getReason() == null ? "Request failed" : exception.getReason(),
                Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> unexpected(Exception exception, HttpServletRequest request) {
        metrics.httpError(HttpStatus.INTERNAL_SERVER_ERROR.value());
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error", Map.of());
    }

    private static ResponseEntity<ApiErrorResponse> response(
            HttpStatus status, String message, Map<String, String> fields) {
        String requestId = MDC.get("requestId");
        return ResponseEntity.status(status)
                .body(new ApiErrorResponse(
                        Instant.now(), status.value(), status.getReasonPhrase(), message, requestId, fields));
    }
}
