package com.kakum.lodge.service;

import com.kakum.lodge.model.Booking;
import com.kakum.lodge.model.DateRange;
import com.kakum.lodge.model.Reservation;
import com.kakum.lodge.model.StayTerms;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.ReservationRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StayCalendarTest {

    private static final Instant NOW = Instant.parse("2026-12-18T09:00:00Z");

    private final ReservationRepository reservations = new ReservationRepository();
    private final BookingRepository bookings = new BookingRepository();
    private final StayCalendar calendar = new StayCalendar(reservations, bookings);

    @Test
    void isTakenWhenAnActiveReservationOverlaps() {
        reserve(3L, "2027-01-08", "2027-01-11");

        assertTrue(calendar.isTaken(3L, range("2027-01-10", "2027-01-12")));
    }

    @Test
    void isTakenWhenAFrontDeskBookingOverlaps() {
        bookings.save(new Booking(null, 3L, LocalDate.parse("2027-02-01"),
                LocalDate.parse("2027-02-04"), 2, "Kofi Mensah", "0201112223"));

        assertTrue(calendar.isTaken(3L, range("2027-02-03", "2027-02-05")));
    }

    @Test
    void isNotTakenOnTheDayOfTurnover() {
        reserve(3L, "2027-01-08", "2027-01-11");

        assertFalse(calendar.isTaken(3L, range("2027-01-11", "2027-01-13")));
    }

    @Test
    void ignoresACancelledReservation() {
        var booked = reserve(3L, "2027-01-08", "2027-01-11");
        reservations.save(booked.cancel(NOW));

        assertFalse(calendar.isTaken(3L, range("2027-01-08", "2027-01-11")));
    }

    @Test
    void ignoresOtherCabins() {
        reserve(2L, "2027-01-08", "2027-01-11");

        assertFalse(calendar.isTaken(3L, range("2027-01-08", "2027-01-11")));
    }

    @Test
    void listsOccupiedRangesFromBothStoresInDateOrder() {
        reserve(2L, "2026-12-01", "2026-12-03");

        assertEquals(
                List.of(range("2026-12-01", "2026-12-03"), range("2026-12-20", "2026-12-23")),
                calendar.occupiedRanges(2L));
    }

    private Reservation reserve(Long cabinId, String checkIn, String checkOut) {
        var dates = range(checkIn, checkOut);
        var terms = new StayTerms(cabinId, dates, 2, "Nana Asante", "0277001122");
        return reservations.save(
                Reservation.book(UUID.randomUUID(), terms, new BigDecimal("1800.00"), NOW));
    }

    private static DateRange range(String checkIn, String checkOut) {
        return new DateRange(LocalDate.parse(checkIn), LocalDate.parse(checkOut));
    }
}