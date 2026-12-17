package com.kakum.lodge.service;

import com.kakum.lodge.dto.AvailabilityResponse;
import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.DateRange;
import com.kakum.lodge.model.Reservation;
import com.kakum.lodge.model.StayTerms;
import com.kakum.lodge.pricing.FlatRatePricing;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.CabinRepository;
import com.kakum.lodge.repository.ReservationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AvailabilityServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-18T09:00:00Z");

    private final ReservationRepository reservations = new ReservationRepository();
    private final AvailabilityService service = new AvailabilityService(
            new CabinRepository(),
            new StayCalendar(reservations, new BookingRepository()),
            new FlatRatePricing());

    @Test
    void aFreeRangeIsAvailableWithItsTotalPrice() {
        var response = service.check(3L, date("2027-01-08"), date("2027-01-11"));

        assertTrue(response.available());
        assertEquals(new BigDecimal("3600.00"), response.totalPrice());
    }

    @Test
    void aTakenRangeIsUnavailableAndHasNoPrice() {
        var response = service.check(2L, date("2026-12-21"), date("2026-12-22"));

        assertFalse(response.available());
        assertNull(response.totalPrice());
    }

    @Test
    void theCheckOutDayOfAnotherStayIsAvailable() {
        var response = service.check(2L, date("2026-12-23"), date("2026-12-25"));

        assertTrue(response.available());
    }

    @Test
    void listsOccupiedRangesFromBothStoresThatEndAfterFrom() {
        reserve(2L, "2026-12-01", "2026-12-03");

        var response = service.check(2L, date("2026-11-30"), date("2026-12-05"));

        assertEquals(
                List.of(range("2026-12-01", "2026-12-03"), range("2026-12-20", "2026-12-23")),
                response.occupied());
    }

    @ParameterizedTest
    @CsvSource({"2026-12-22, 1", "2026-12-23, 0"})
    void leavesOutARangeThatEndsOnOrBeforeFrom(String from, int expectedRanges) {
        var response = service.check(2L, date(from), date("2026-12-30"));

        assertEquals(expectedRanges, response.occupied().size());
    }

    @Test
    void refusesAnUnknownCabin() {
        var error = assertThrows(NotFoundException.class,
                () -> service.check(99L, date("2027-01-08"), date("2027-01-11")));

        assertEquals("Cabin 99 not found", error.getMessage());
    }

    @Test
    void refusesAToThatIsNotAfterFrom() {
        var error = assertThrows(BadRequestException.class,
                () -> service.check(3L, date("2027-01-08"), date("2027-01-08")));

        assertEquals("Check-out must be after check-in", error.getMessage());
    }

    private void reserve(Long cabinId, String checkIn, String checkOut) {
        var dates = new DateRange(date(checkIn), date(checkOut));
        var terms = new StayTerms(cabinId, dates, 2, "Nana Asante", "0277001122");
        reservations.save(
                Reservation.book(UUID.randomUUID(), terms, new BigDecimal("1800.00"), NOW));
    }

    private static AvailabilityResponse.Range range(String checkIn, String checkOut) {
        return new AvailabilityResponse.Range(date(checkIn), date(checkOut));
    }

    private static LocalDate date(String value) {
        return LocalDate.parse(value);
    }
}