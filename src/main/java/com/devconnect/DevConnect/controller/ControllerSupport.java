package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.service.DuplicateResourceException;
import com.devconnect.DevConnect.service.InvalidRequestException;
import com.devconnect.DevConnect.service.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Shared HTTP status mapping helper for controllers so service exceptions map consistently
 * to 404, 409, and 400 responses without duplicating error-handling blocks.
 */
final class ControllerSupport {

    private ControllerSupport() {}

    static ResponseEntity<?> handle(Supplier<ResponseEntity<?>> action) {
        try {
            return action.get();
        } catch (ResourceNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", ex.getMessage()));
        } catch (DuplicateResourceException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", ex.getMessage()));
        } catch (InvalidRequestException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", ex.getMessage()));
        }
    }
}
