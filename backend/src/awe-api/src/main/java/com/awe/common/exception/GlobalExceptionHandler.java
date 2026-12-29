package com.awe.common.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AweException.class)
    public ResponseEntity<Map<String, Object>> handleAwe(AweException ex) {
        return ResponseEntity.status(ex.getStatus()).body(Map.of(
            "title", ex.getTitle(),
            "detail", ex.getMessage(),
            "message", ex.getMessage(),
            "status", ex.getStatus().value()
        ));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
            "title", "Access Denied",
            "detail", "You do not have permission to perform this action.",
            "message", "You do not have permission to perform this action.",
            "status", 403
        ));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleIntegrity(DataIntegrityViolationException ex) {
        String msg = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : "Database constraint violation.";
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
            "title", "Duplicate or Constraint Error",
            "detail", msg,
            "message", msg,
            "status", 409
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
            "title", "Server Error",
            "detail", ex.getMessage() != null ? ex.getMessage() : "An unexpected error occurred.",
            "message", ex.getMessage() != null ? ex.getMessage() : "An unexpected error occurred.",
            "status", 500
        ));
    }
}
