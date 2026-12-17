package com.kakum.lodge.service;

import com.kakum.lodge.dto.ReservationRequest;
import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.CabinUnavailableException;
import com.kakum.lodge.exception.IdReusedException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.ReservationEvent;
import com.kakum.lodge.model.ReservationStatus;
import com.kakum.lodge.pricing.FlatRatePricing;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.CabinRepository;
import com.kakum.lodge.repository.ReservationRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-18T09:00:00Z");

    private final ReservationRepository reservations = new ReservationRepository();
    private final ReservationService service = new ReservationService(
            reservations,
            new CabinRepository(),
            new StayCalendar(reservations, new BookingRepository()),
            new FlatRatePricing(),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void createsAReservationPricedByTheServer() {
        var result = service.reserve(UUID.randomUUID(), request(3L, "2027-01-08", "2027-01-11", 2));

        assertTrue(result.created());
        assertEquals(new BigDecimal("3600.00"), result.reservation().totalPrice());
        assertEquals(ReservationStatus.CONFIRMED, result.reservation().status());
    }

    @Test
    void repeatingARequestReturnsTheFirstResultWithoutBookingAgain() {
        var id = UUID.randomUUID();
        var request = request(3L, "2027-01-08", "2027-01-11", 2);

        var first = service.reserve(id, request);
        var second = service.reserve(id, request);

        assertFalse(second.created());
        assertEquals(first.reservation(), second.reservation());
        assertEquals(1, service.list(null).size());
        assertEquals(1, service.history(id).size());
    }

    @Test
    void refusesAnIdReusedForDifferentTerms() {
        var id = UUID.randomUUID();
        service.reserve(id, request(3L, "2027-01-08", "2027-01-11", 2));

        assertThrows(IdReusedException.class,
                () -> service.reserve(id, request(3L, "2027-02-08", "2027-02-11", 2)));
        assertEquals(1, service.list(null).size());
    }

    @Test
    void refusesDatesTakenByAnotherReservation() {
        service.reserve(UUID.randomUUID(), request(3L, "2027-01-08", "2027-01-11", 2));

        var error = assertThrows(CabinUnavailableException.class,
                () -> service.reserve(UUID.randomUUID(), request(3L, "2027-01-10", "2027-01-12", 2)));

        assertEquals("Cabin 3 is already booked for those dates", error.getMessage());
        assertEquals(1, service.list(null).size());
    }

    @Test
    void refusesDatesTakenByAFrontDeskBooking() {
        assertThrows(CabinUnavailableException.class,
                () -> service.reserve(UUID.randomUUID(), request(2L, "2026-12-21", "2026-12-22", 2)));
    }

    @Test
    void allowsTurnoverOnTheCheckOutDay() {
        service.reserve(UUID.randomUUID(), request(3L, "2027-01-08", "2027-01-11", 2));

        var result = service.reserve(UUID.randomUUID(), request(3L, "2027-01-11", "2027-01-13", 2));

        assertTrue(result.created());
    }

    @Test
    void refusesAnUnknownCabin() {
        var error = assertThrows(NotFoundException.class,
                () -> service.reserve(UUID.randomUUID(), request(99L, "2027-01-08", "2027-01-11", 2)));

        assertEquals("Cabin 99 not found", error.getMessage());
    }

    @Test
    void refusesMoreGuestsThanTheCabinSleeps() {
        var error = assertThrows(BadRequestException.class,
                () -> service.reserve(UUID.randomUUID(), request(1L, "2027-01-08", "2027-01-11", 3)));

        assertEquals("Cabin 1 sleeps 2 guests", error.getMessage());
    }

    @Test
    void cancellingKeepsTheRecordAndAppendsAnEvent() {
        var id = UUID.randomUUID();
        service.reserve(id, request(3L, "2027-01-08", "2027-01-11", 2));

        service.cancel(id);

        var types = service.history(id).stream().map(event -> event.type()).toList();
        assertEquals(ReservationStatus.CANCELLED, service.get(id).status());
        assertEquals(List.of(ReservationEvent.Type.CREATED, ReservationEvent.Type.CANCELLED), types);
    }

    @Test
    void cancellingTwiceAddsNoSecondEvent() {
        var id = UUID.randomUUID();
        service.reserve(id, request(3L, "2027-01-08", "2027-01-11", 2));

        service.cancel(id);
        service.cancel(id);

        assertEquals(2, service.history(id).size());
    }

    @Test
    void cancellingFreesTheDatesForANewReservation() {
        var id = UUID.randomUUID();
        service.reserve(id, request(3L, "2027-01-08", "2027-01-11", 2));
        service.cancel(id);

        var result = service.reserve(UUID.randomUUID(), request(3L, "2027-01-08", "2027-01-11", 2));

        assertTrue(result.created());
    }

    @Test
    void retryingACancelledReservationDoesNotReviveIt() {
        var id = UUID.randomUUID();
        var request = request(3L, "2027-01-08", "2027-01-11", 2);
        service.reserve(id, request);
        service.cancel(id);

        var retry = service.reserve(id, request);

        assertFalse(retry.created());
        assertEquals(ReservationStatus.CANCELLED, retry.reservation().status());
    }

    @Test
    void listsOnlyTheRequestedCabin() {
        service.reserve(UUID.randomUUID(), request(3L, "2027-01-08", "2027-01-11", 2));
        service.reserve(UUID.randomUUID(), request(2L, "2027-01-08", "2027-01-11", 2));

        var found = service.list(3L);

        assertEquals(1, found.size());
        assertEquals(3L, found.getFirst().cabinId());
        assertEquals(2, service.list(null).size());
    }

    @Test
    void reportsAnUnknownReservationAsNotFound() {
        var id = UUID.randomUUID();

        assertThrows(NotFoundException.class, () -> service.get(id));
        assertThrows(NotFoundException.class, () -> service.cancel(id));
        assertThrows(NotFoundException.class, () -> service.history(id));
    }

    @Test
    void simultaneousRetriesCreateExactlyOneReservation() throws Exception {
        var id = UUID.randomUUID();
        var request = request(3L, "2027-01-08", "2027-01-11", 2);
        var start = new CountDownLatch(1);
        List<Future<ReservationService.Result>> attempts;

        try (var executor = Executors.newFixedThreadPool(8)) {
            attempts = IntStream.range(0, 8)
                    .mapToObj(attempt -> executor.submit(() -> {
                        start.await();
                        return service.reserve(id, request);
                    }))
                    .toList();
            start.countDown();
        }

        var created = 0;
        for (var attempt : attempts) {
            if (attempt.get().created()) {
                created++;
            }
        }
        assertEquals(1, created);
        assertEquals(1, service.list(null).size());
    }

    private static ReservationRequest request(Long cabinId, String checkIn, String checkOut,
                                              int guests) {
        return new ReservationRequest(cabinId, LocalDate.parse(checkIn),
                LocalDate.parse(checkOut), guests, "Nana Asante", "0277001122");
    }
}