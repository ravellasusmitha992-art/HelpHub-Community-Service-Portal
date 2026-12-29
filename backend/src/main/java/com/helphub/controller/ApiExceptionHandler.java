package com.helphub.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String,String>> status(ResponseStatusException error) {
        String message = error.getReason();
        if (message == null || message.isBlank()) {
            HttpStatus known = HttpStatus.resolve(error.getStatusCode().value());
            message = known == null ? "Request failed." : known.getReasonPhrase();
        }
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", message));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<Map<String,String>> malformed(Exception error) {
        return ResponseEntity.badRequest().body(Map.of("message", "Check the request fields and their format."));
    }
}
