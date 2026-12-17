package com.kakum.lodge.model;

import com.kakum.lodge.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StayTermsTest {

    private static final LocalDate CHECK_IN = LocalDate.parse("2027-01-08");

    @Test
    void acceptsTheLongestAllowedStay() {
        assertDoesNotThrow(() -> termsFor(365));
    }

    @Test
    void rejectsAStayOneNightTooLong() {
        assertThrows(BadRequestException.class, () -> termsFor(366));
    }

    @Test
    void rejectsNullDatesAndCabinId() {
        assertThrows(BadRequestException.class,
                () -> new StayTerms(3L, null, 2, "Nana Asante", "0277001122"));
        assertThrows(BadRequestException.class,
                () -> new StayTerms(null,
                        new DateRange(CHECK_IN, CHECK_IN.plusDays(2)), 2, "Nana Asante", "0277001122"));
    }

    private static StayTerms termsFor(int nights) {
        var dates = new DateRange(CHECK_IN, CHECK_IN.plusDays(nights));
        return new StayTerms(3L, dates, 2, "Nana Asante", "0277001122");
    }
}