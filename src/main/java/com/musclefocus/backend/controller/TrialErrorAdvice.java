package com.musclefocus.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** Return the form's status directly, including for anonymous registration requests. */
@RestControllerAdvice(assignableTypes = {AuthController.class, WorkoutController.class})
public class TrialErrorAdvice {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Void> formError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).build();
    }
}
