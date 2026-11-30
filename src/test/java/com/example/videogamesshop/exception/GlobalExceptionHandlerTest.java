package com.example.videogamesshop.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.videogamesshop.dto.error.ApiErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldReturnSanitizedConflictResponseForDataIntegrityViolation() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/users");
        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "could not execute statement",
                new RuntimeException("duplicate key value violates unique constraint \"users_username_key\"")
        );

        ResponseEntity<ApiErrorResponse> response = handler.handleConflictException(exception, request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(ApiErrorCode.CONFLICT_ERROR, response.getBody().code());
        assertEquals("Request conflicts with the current state of the resource",
                response.getBody().message());
        assertTrue(response.getBody().details().isEmpty());
    }

    @Test
    void shouldReturnForbiddenResponseForAccessDeniedException() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users/2");

        ResponseEntity<ApiErrorResponse> response = handler.handleAccessDeniedException(
                new AccessDeniedException("Access is denied"),
                request
        );

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertEquals(ApiErrorCode.FORBIDDEN, response.getBody().code());
        assertEquals("Access is denied", response.getBody().message());
    }

    @Test
    void shouldReturnNotFoundResponseForNoResourceFoundException() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/missing");
        NoResourceFoundException exception = new NoResourceFoundException(
                HttpMethod.POST, "/api/missing", "/api/missing");

        ResponseEntity<ApiErrorResponse> response = handler.handleNotFoundEndpointException(exception, request);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(ApiErrorCode.NOT_FOUND, response.getBody().code());
    }

    @Test
    void shouldReturnMethodNotAllowedAndOptimisticConflictResponses() {
        MockHttpServletRequest request = new MockHttpServletRequest("PATCH", "/api/orders");

        ResponseEntity<ApiErrorResponse> methodResponse = handler.handleMethodNotSupportedException(
                new HttpRequestMethodNotSupportedException("PATCH"),
                request
        );
        ResponseEntity<ApiErrorResponse> conflictResponse = handler.handleOptimisticLockingFailureException(
                new OptimisticLockingFailureException("Concurrent update"),
                request
        );

        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, methodResponse.getStatusCode());
        assertEquals(ApiErrorCode.REQUEST_ERROR, methodResponse.getBody().code());
        assertEquals(HttpStatus.CONFLICT, conflictResponse.getStatusCode());
        assertEquals(ApiErrorCode.CONFLICT_ERROR, conflictResponse.getBody().code());
    }
}
