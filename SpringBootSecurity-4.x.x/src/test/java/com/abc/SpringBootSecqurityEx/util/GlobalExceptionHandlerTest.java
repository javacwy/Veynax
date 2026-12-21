package com.abc.SpringBootSecqurityEx.util;

import com.abc.SpringBootSecqurityEx.dtos.ApiErrorResponse;
import com.abc.SpringBootSecqurityEx.secqurity.AuthEntryPointJwt;
import com.abc.SpringBootSecqurityEx.secqurity.SimpleAccessDeniedHandler;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsEntityNotFoundToBackwardCompatibleNotFoundError() {
        var response = handler.handleNotFound(new EntityNotFoundException("Part not found: P-1"), request());

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().status());
        assertEquals(404, response.getBody().status_code());
        assertEquals("NOT_FOUND", response.getBody().code());
        assertEquals("Part not found: P-1", response.getBody().message());
        assertEquals(response.getBody().message(), response.getBody().reason());
        assertEquals(List.of(), response.getBody().data());
        assertEquals("/api/v1/engineering/parts/1", response.getBody().path());
    }

    @Test
    void returnsFieldErrorsForBeanValidationFailures() {
        var binding = new BeanPropertyBindingResult(new Object(), "request");
        binding.addError(new FieldError("request", "items[0].quantity", 0, false,
                null, null, "must be greater than or equal to 1"));
        var exception = new MethodArgumentNotValidException(null, binding);

        var response = handler.handleMethodArgumentNotValid(exception, request());

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("VALIDATION_FAILED", response.getBody().code());
        assertEquals(List.of("must be greater than or equal to 1"), response.getBody().errors());
        assertEquals(List.of("must be greater than or equal to 1"),
                response.getBody().fieldErrors().get("items[0].quantity"));
    }

    @Test
    void mapsDataIntegrityConflictsWithoutLeakingDatabaseDetails() {
        var response = handler.handleDataIntegrity(
                new DataIntegrityViolationException("private SQL constraint detail"), request());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("DATA_CONFLICT", response.getBody().code());
        assertFalse(response.getBody().message().contains("private SQL"));
    }

    @Test
    void mapsInvalidArgumentsAndStateConflictsToClientStatuses() {
        var invalidArgument = handler.handleIllegalArgument(new IllegalArgumentException("Invalid quantity."), request());
        var stateConflict = handler.handleIllegalState(new IllegalStateException("Cannot transition from CLOSED."), request());

        assertEquals(HttpStatus.BAD_REQUEST, invalidArgument.getStatusCode());
        assertEquals("INVALID_ARGUMENT", invalidArgument.getBody().code());
        assertEquals(HttpStatus.CONFLICT, stateConflict.getStatusCode());
        assertEquals("STATE_CONFLICT", stateConflict.getBody().code());
    }

    @Test
    void hidesUnexpectedExceptionDetails() {
        var response = handler.handleUnexpected(new RuntimeException("secret internal detail"), request());

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("INTERNAL_ERROR", response.getBody().code());
        assertFalse(response.getBody().message().contains("secret internal detail"));
        assertFalse(response.getBody().errors().toString().contains("secret internal detail"));
    }

    @Test
    void authenticationAndAuthorizationHandlersUseTheCommonSafeEnvelope() throws Exception {
        var request = request();
        var unauthorized = new MockHttpServletResponse();
        new AuthEntryPointJwt().commence(request, unauthorized, new BadCredentialsException("secret auth detail"));

        assertEquals(HttpStatus.UNAUTHORIZED.value(), unauthorized.getStatus());
        Assertions.assertTrue(unauthorized.getContentAsString().contains("\"errors\""));
        Assertions.assertTrue(unauthorized.getContentAsString().contains("\"message\""));
        Assertions.assertFalse(unauthorized.getContentAsString().contains("secret auth detail"));

        var forbidden = new MockHttpServletResponse();
        new SimpleAccessDeniedHandler().handle(request, forbidden, new AccessDeniedException("secret access detail"));

        assertEquals(HttpStatus.FORBIDDEN.value(), forbidden.getStatus());
        Assertions.assertTrue(forbidden.getContentAsString().contains("\"status_code\":403"));
        Assertions.assertFalse(forbidden.getContentAsString().contains("secret access detail"));
    }

    private MockHttpServletRequest request() {
        var request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/engineering/parts/1");
        return request;
    }
}
