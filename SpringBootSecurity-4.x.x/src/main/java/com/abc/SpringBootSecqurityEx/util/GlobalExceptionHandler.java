package com.abc.SpringBootSecqurityEx.util;

import com.abc.SpringBootSecqurityEx.dtos.ApiErrorResponse;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({NotFoundException.class, EntityNotFoundException.class})
    public ResponseEntity<ApiErrorResponse> handleNotFound(Exception ex, HttpServletRequest request) {
        String message = safeMessage(ex, "The requested record was not found.");
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", message, List.of(message), Map.of(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        boolean anonymous = authentication == null
                || authentication instanceof AnonymousAuthenticationToken;
        HttpStatus status = anonymous ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN;
        String message = anonymous
                ? "Authentication required."
                : "You do not have permission to perform this action.";
        return error(status, anonymous ? "UNAUTHENTICATED" : "ACCESS_DENIED",
                message, List.of(message), Map.of(), request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleAuthentication(
            AuthenticationException ex, HttpServletRequest request) {
        String message = "Authentication required.";
        return error(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED",
                message, List.of(message), Map.of(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, List<String>> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.groupingBy(error -> error.getField(), Collectors.mapping(
                        error -> error.getDefaultMessage() == null ? "Invalid value." : error.getDefaultMessage(),
                        Collectors.toList())));
        return validationError(fieldErrors, request);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiErrorResponse> handleBindException(BindException ex, HttpServletRequest request) {
        Map<String, List<String>> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.groupingBy(error -> error.getField(), Collectors.mapping(
                        error -> error.getDefaultMessage() == null ? "Invalid value." : error.getDefaultMessage(),
                        Collectors.toList())));
        return validationError(fieldErrors, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {
        Map<String, List<String>> fieldErrors = ex.getConstraintViolations().stream()
                .collect(Collectors.groupingBy(violation -> violation.getPropertyPath().toString(),
                        Collectors.mapping(ConstraintViolation::getMessage, Collectors.toList())));
        return validationError(fieldErrors, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableBody(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY", "Request body is missing or malformed.",
                List.of("Request body is missing or malformed."), Map.of(), request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex, HttpServletRequest request) {
        String message = safeMessage(ex, "The request contains an invalid value.");
        return error(HttpStatus.BAD_REQUEST, "INVALID_ARGUMENT", message, List.of(message), Map.of(), request);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalState(
            IllegalStateException ex, HttpServletRequest request) {
        String message = safeMessage(ex, "The requested operation conflicts with the current state.");
        return error(HttpStatus.CONFLICT, "STATE_CONFLICT", message, List.of(message), Map.of(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(
            DataIntegrityViolationException ex, HttpServletRequest request) {
        String message = "The request conflicts with existing data.";
        return error(HttpStatus.CONFLICT, "DATA_CONFLICT", message, List.of(message), Map.of(), request);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> handleResponseStatus(
            ResponseStatusException ex, HttpServletRequest request) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) status = HttpStatus.INTERNAL_SERVER_ERROR;
        String message = status.is5xxServerError()
                ? "The server could not complete the request."
                : safeMessage(ex, status.getReasonPhrase());
        return error(status, status.name(), message, List.of(message), Map.of(), request);
    }

    @ExceptionHandler(ErrorResponseException.class)
    public ResponseEntity<ApiErrorResponse> handleFrameworkError(
            ErrorResponseException ex, HttpServletRequest request) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) status = HttpStatus.INTERNAL_SERVER_ERROR;
        String message = status.is5xxServerError()
                ? "The server could not complete the request."
                : status.getReasonPhrase();
        return error(status, status.name(), message, List.of(message), Map.of(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        String message = "An unexpected server error occurred.";
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", message, List.of(message), Map.of(), request);
    }

    private ResponseEntity<ApiErrorResponse> validationError(
            Map<String, List<String>> fieldErrors, HttpServletRequest request) {
        List<String> errors = fieldErrors.values().stream().flatMap(List::stream).toList();
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.",
                errors, fieldErrors, request);
    }

    private ResponseEntity<ApiErrorResponse> error(
            HttpStatus status, String code, String message, List<String> errors,
            Map<String, List<String>> fieldErrors, HttpServletRequest request) {
        ApiErrorResponse body = ApiErrorResponse.of(status.value(), code, status.getReasonPhrase(),
                message, errors, request.getRequestURI(), fieldErrors);
        return ResponseEntity.status(status).body(body);
    }

    private String safeMessage(Exception ex, String fallback) {
        return ex.getMessage() == null || ex.getMessage().isBlank() ? fallback : ex.getMessage();
    }
}
