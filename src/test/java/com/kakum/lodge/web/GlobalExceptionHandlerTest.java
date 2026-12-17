package com.kakum.lodge.web;

import com.kakum.lodge.exception.CabinUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.kakum.lodge.exception.NotFoundException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.core.MethodParameter;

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

        @Test
    void mapsANotFoundTo404WithItsMessage() {
        var response = handler.notFound(new NotFoundException("Reservation 1 not found"));

        assertAll(
                () -> assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode()),
                () -> assertEquals("Reservation 1 not found", response.getBody().message()));
    }

    @Test
    void mapsAValidationFailureTo400WithFieldDetail() throws Exception {
        var binding = new BeanPropertyBindingResult(new Object(), "request");
        binding.addError(new FieldError("request", "guestName", "must not be blank"));
        binding.addError(new FieldError("request", "guests", "must be greater than or equal to 1"));
        var ex = new MethodArgumentNotValidException(
                new MethodParameter(this.getClass().getDeclaredMethod("mapsAValidationFailureTo400WithFieldDetail"), -1),
                binding);

        var response = handler.invalid(ex);

        assertAll(
                () -> assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode()),
                () -> assertEquals("must not be blank", response.getBody().fields().get("guestName")),
                () -> assertEquals("must be greater than or equal to 1", response.getBody().fields().get("guests")));
    }
}