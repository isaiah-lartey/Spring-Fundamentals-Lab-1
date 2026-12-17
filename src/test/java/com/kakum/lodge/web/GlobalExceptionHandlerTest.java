package com.kakum.lodge.web;

import com.kakum.lodge.exception.CabinUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsAConflictTo409WithItsMessage() {
        var response = handler.conflict(new CabinUnavailableException(2L));

        assertAll(
                () -> assertEquals(HttpStatus.CONFLICT, response.getStatusCode()),
                () -> assertEquals("Cabin 2 is already booked for those dates",
                        response.getBody().message()));
    }
}