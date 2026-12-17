package com.kakum.lodge.dto;

import com.kakum.lodge.model.DateRange;
import com.kakum.lodge.model.StayTerms;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationRequestTest {

    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsAValidRequest() {
        assertTrue(VALIDATOR.validate(valid()).isEmpty());
    }

    @Test
    void flagsEachInvalidField() {
        var invalid = new ReservationRequest(3L, null, LocalDate.parse("2027-01-11"), 0, " ", null);

        var fields = VALIDATOR.validate(invalid).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertEquals(Set.of("checkIn", "guests", "guestName", "phone"), fields);
    }

    @Test
    void buildsTheStayTerms() {
        var dates = new DateRange(LocalDate.parse("2027-01-08"), LocalDate.parse("2027-01-11"));

        assertEquals(new StayTerms(3L, dates, 2, "Nana Asante", "0277001122"), valid().toTerms());
    }

    private static ReservationRequest valid() {
        return new ReservationRequest(3L, LocalDate.parse("2027-01-08"),
                LocalDate.parse("2027-01-11"), 2, "Nana Asante", "0277001122");
    }
}