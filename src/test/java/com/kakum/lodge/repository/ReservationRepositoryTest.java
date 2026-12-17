package com.kakum.lodge.repository;

import com.kakum.lodge.model.DateRange;
import com.kakum.lodge.model.Reservation;
import com.kakum.lodge.model.StayTerms;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReservationRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-18T09:00:00Z");

    private final ReservationRepository repository = new ReservationRepository();

    @Test
    void savingTheSameIdReplacesTheReservation() {
        var booked = reservationFor(3L);
        repository.save(booked);

        var cancelled = repository.save(booked.cancel(NOW));

        assertEquals(List.of(cancelled), repository.findAll());
    }

    @Test
    void findsOnlyTheRequestedCabin() {
        var wanted = repository.save(reservationFor(3L));
        repository.save(reservationFor(2L));

        assertEquals(List.of(wanted), repository.findByCabinId(3L));
    }

    private static Reservation reservationFor(Long cabinId) {
        var dates = new DateRange(LocalDate.parse("2027-01-08"), LocalDate.parse("2027-01-11"));
        var terms = new StayTerms(cabinId, dates, 2, "Nana Asante", "0277001122");
        return Reservation.book(UUID.randomUUID(), terms, new BigDecimal("3600.00"), NOW);
    }
}