package org.example.projeto.shared.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.example.projeto.subscriptions.domain.InvalidWebhookSignatureException;
import org.example.projeto.support.domain.SupportMessageNotFoundException;
import org.example.projeto.support.domain.SupportMessageNotReclassifiableException;
import org.example.projeto.support.domain.SupportMessageStatus;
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

    @Test
    void invalidWebhookSignatureReturnsUnauthorized() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/webhooks/stripe");

        ResponseEntity<ApiError> response = handler.handleInvalidWebhookSignature(
                new InvalidWebhookSignatureException("Assinatura do webhook inválida"),
                request
        );

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Assinatura do webhook inválida", response.getBody().message());
    }

    @Test
    void supportMessageNotFoundReturns404() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/support/messages/9/reclassify");

        ResponseEntity<ApiError> response = handler.handleSupportMessageNotFound(
                new SupportMessageNotFoundException(9L),
                request
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void supportMessageNotReclassifiableReturns409() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/support/messages/9/reclassify");

        ResponseEntity<ApiError> response = handler.handleSupportMessageNotReclassifiable(
                new SupportMessageNotReclassifiableException(9L, SupportMessageStatus.CLASSIFIED),
                request
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }
}
