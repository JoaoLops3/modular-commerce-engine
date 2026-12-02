package org.example.projeto.shared.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void unexpectedExceptionReturnsGenericMessageWithoutDetails() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/demo");

        ResponseEntity<ApiError> response = handler.handleUnexpected(
                new RuntimeException("segredo-interno-db"),
                request
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        ApiError body = response.getBody();
        assertEquals(500, body.status());
        assertEquals("/api/demo", body.path());
        assertTrue(body.message().contains("erro inesperado"));
        assertTrue(!body.message().contains("segredo-interno-db"));
    }

    @Test
    void illegalArgumentReturnsBadRequestWithSafeMessage() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/demo");

        ResponseEntity<ApiError> response = handler.handleIllegalArgument(
                new IllegalArgumentException("quantidade inválida"),
                request
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("quantidade inválida", response.getBody().message());
    }
}
