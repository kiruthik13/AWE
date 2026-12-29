package com.awe.common.exception;

import org.springframework.http.HttpStatus;

public class AweException extends RuntimeException {
    private final HttpStatus status;
    private final String title;

    public AweException(HttpStatus status, String title, String message) {
        super(message);
        this.status = status;
        this.title = title;
    }

    public HttpStatus getStatus() { return status; }
    public String getTitle() { return title; }

    public static AweException badRequest(String msg) {
        return new AweException(HttpStatus.BAD_REQUEST, "Validation Error", msg);
    }

    public static AweException notFound(String entity, Object id) {
        return new AweException(HttpStatus.NOT_FOUND, "Not Found", entity + " #" + id + " was not found.");
    }

    public static AweException conflict(String msg) {
        return new AweException(HttpStatus.CONFLICT, "Conflict", msg);
    }

    public static AweException forbidden(String msg) {
        return new AweException(HttpStatus.FORBIDDEN, "Access Denied", msg);
    }
}
