package com.kakum.lodge.model;

import com.kakum.lodge.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DateRangeTest {

    private final DateRange booked = range("2027-01-08", "2027-01-11");

    @ParameterizedTest
    @CsvSource({
        "2027-01-05, 2027-01-08, false",
        "2027-01-05, 2027-01-09, true",
        "2027-01-09, 2027-01-10, true",
        "2027-01-10, 2027-01-14, true",
        "2027-01-11, 2027-01-14, false"
    })
    void overlapsOnlyWhenANightIsShared(String checkIn, String checkOut, boolean expected) {
        assertEquals(expected, booked.overlaps(range(checkIn, checkOut)));
    }

    @Test
    void countsNights() {
        assertEquals(3, booked.nights());
    }

    @Test
    void rejectsNullDates() {
        assertThrows(BadRequestException.class, () -> new DateRange(null, LocalDate.parse("2027-01-11")));
        assertThrows(BadRequestException.class, () -> new DateRange(LocalDate.parse("2027-01-08"), null));
    }

    @ParameterizedTest
    @CsvSource({"2027-01-08", "2027-01-07"})
    void rejectsCheckOutNotAfterCheckIn(String checkOut) {
        var error = assertThrows(BadRequestException.class,
                () -> range("2027-01-08", checkOut));

        assertEquals("Check-out must be after check-in", error.getMessage());
    }

    private static DateRange range(String checkIn, String checkOut) {
        return new DateRange(LocalDate.parse(checkIn), LocalDate.parse(checkOut));
    }
}