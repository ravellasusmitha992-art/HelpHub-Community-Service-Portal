
package com.helphub.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void returnsCustomStatusMessage() {
        ResponseEntity<Map<String, String>> response =
                handler.status(new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));

        assertEquals(404, response.getStatusCode().value());
        assertEquals("Task not found", response.getBody().get("message"));
    }

    @Test
    void returnsDefaultMessageWhenReasonIsNull() {
        ResponseEntity<Map<String, String>> response =
                handler.status(new ResponseStatusException(HttpStatus.BAD_REQUEST));

        assertEquals("Bad Request", response.getBody().get("message"));
    }

    @Test
    void returnsDefaultMessageWhenReasonIsBlank() {
        ResponseEntity<Map<String, String>> response =
                handler.status(new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "  "));

        assertEquals("Internal Server Error", response.getBody().get("message"));
    }

    @Test
    void handlesMalformedRequest() {
        ResponseEntity<Map<String, String>> response = handler.malformed(new Exception());

        assertEquals(400, response.getStatusCode().value());
        assertEquals("Check the request fields and their format.",
                response.getBody().get("message"));
    }
        @Test
    void returnsUnauthorizedStatusWithCustomMessage() {
        ResponseEntity<Map<String, String>> response =
                handler.status(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Please login again"));

        assertEquals(401, response.getStatusCode().value());
        assertEquals("Please login again", response.getBody().get("message"));
    }

    @Test
    void handlesMissingRequestParameter() throws Exception {
        var error = new org.springframework.web.bind.MissingServletRequestParameterException(
                "email", "String");

        ResponseEntity<Map<String, String>> response = handler.malformed(error);

        assertEquals(400, response.getStatusCode().value());
        assertEquals("Check the request fields and their format.",
                response.getBody().get("message"));
    }

    @Test
    void handlesUnreadableRequestBody() {
        var error = new org.springframework.http.converter.HttpMessageNotReadableException(
                "Invalid request body");

        ResponseEntity<Map<String, String>> response = handler.malformed(error);

        assertEquals(400, response.getStatusCode().value());
        assertEquals("Check the request fields and their format.",
                response.getBody().get("message"));
    }
}
