package com.kakum.lodge.dto;

import com.kakum.lodge.model.DateRange;
import com.kakum.lodge.model.Reservation;
import com.kakum.lodge.model.ReservationEvent;
import com.kakum.lodge.model.ReservationStatus;
import com.kakum.lodge.model.StayTerms;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReservationResponseTest {

    private static final Instant BOOKED_AT = Instant.parse("2026-12-18T09:00:00Z");
    private static final UUID ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private final Reservation booked = Reservation.book(ID,
            new StayTerms(3L,
                    new DateRange(LocalDate.parse("2027-01-08"), LocalDate.parse("2027-01-11")),
                    2, "Nana Asante", "0277001122"),
            new BigDecimal("3600.00"),
            BOOKED_AT);

    @Test
    void mapsAReservationWithItsNightsPriceAndStatus() {
        var expected = new ReservationResponse(ID, 3L, LocalDate.parse("2027-01-08"),
                LocalDate.parse("2027-01-11"), 2, "Nana Asante", "0277001122", 3,
                new BigDecimal("3600.00"), ReservationStatus.CONFIRMED);

        assertEquals(expected, ReservationResponse.from(booked));
    }

    @Test
    void mapsAHistoryEventWithItsTermsAndPrice() {
        var expected = new ReservationEventResponse(ReservationEvent.Type.CREATED, BOOKED_AT, 3L,
                LocalDate.parse("2027-01-08"), LocalDate.parse("2027-01-11"), 2, "Nana Asante",
                "0277001122", new BigDecimal("3600.00"));

        assertEquals(expected, ReservationEventResponse.from(booked.events().getFirst()));
    }
}