package com.kakum.lodge.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReservationTest {

    private static final Instant BOOKED_AT = Instant.parse("2026-12-18T09:00:00Z");
    private static final Instant CANCELLED_AT = Instant.parse("2026-12-19T09:00:00Z");

    private final Reservation booked = Reservation.book(
            UUID.randomUUID(),
            new StayTerms(3L,
                    new DateRange(LocalDate.parse("2027-01-08"), LocalDate.parse("2027-01-11")),
                    2, "Nana Asante", "0277001122"),
            new BigDecimal("3600.00"),
            BOOKED_AT);

    @Test
    void startsConfirmed() {
        assertEquals(ReservationStatus.CONFIRMED, booked.status());
    }

    @Test
    void cancellingAppendsAnEventToTheHistory() {
        var cancelled = booked.cancel(CANCELLED_AT);

        var types = cancelled.events().stream().map(ReservationEvent::type).toList();
        assertEquals(
                List.of(ReservationEvent.Type.CREATED, ReservationEvent.Type.CANCELLED),
                types);
    }

    @Test
    void cancellingLeavesTheOriginalUnchanged() {
        booked.cancel(CANCELLED_AT);

        assertEquals(ReservationStatus.CONFIRMED, booked.status());
    }

    @Test
    void cancellingTwiceChangesNothing() {
        var cancelled = booked.cancel(CANCELLED_AT);

        assertSame(cancelled, cancelled.cancel(CANCELLED_AT));
    }

    @Test
    void historyCannotBeEditedFromOutside() {
        assertThrows(UnsupportedOperationException.class, () -> booked.events().clear());
    }
}