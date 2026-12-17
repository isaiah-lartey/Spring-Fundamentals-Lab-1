package com.kakum.lodge.repository;

import com.kakum.lodge.model.DateRange;
import com.kakum.lodge.model.Reservation;
import com.kakum.lodge.model.StayTerms;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void concurrentSavesOfTheSameIdLeaveOneEntry() throws Exception {
        UUID id = UUID.randomUUID();
        var dates = new DateRange(LocalDate.parse("2027-01-08"), LocalDate.parse("2027-01-11"));
        var terms = new StayTerms(3L, dates, 2, "Nana Asante", "0277001122");
        Reservation reservation = Reservation.book(id, terms, new BigDecimal("3600.00"), NOW);

        int threads = 8;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (int i = 0; i < threads; i++) {
                pool.submit(() -> {
                    start.await();
                    repository.save(reservation);
                    return null;
                });
            }
            start.countDown();
            pool.shutdown();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }

        assertEquals(1, repository.findAll().size());
        assertEquals(reservation, repository.findById(id).orElseThrow());
    }

    private static Reservation reservationFor(Long cabinId) {
        var dates = new DateRange(LocalDate.parse("2027-01-08"), LocalDate.parse("2027-01-11"));
        var terms = new StayTerms(cabinId, dates, 2, "Nana Asante", "0277001122");
        return Reservation.book(UUID.randomUUID(), terms, new BigDecimal("3600.00"), NOW);
    }
}