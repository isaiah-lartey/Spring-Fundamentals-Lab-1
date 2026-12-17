package com.kakum.lodge.service;

import com.kakum.lodge.dto.ReservationEventResponse;
import com.kakum.lodge.dto.ReservationRequest;
import com.kakum.lodge.dto.ReservationResponse;
import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.CabinUnavailableException;
import com.kakum.lodge.exception.IdReusedException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.model.Reservation;
import com.kakum.lodge.model.StayTerms;
import com.kakum.lodge.pricing.PricingPolicy;
import com.kakum.lodge.repository.CabinRepository;
import com.kakum.lodge.repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class ReservationService {

    public record Result(ReservationResponse reservation, boolean created) {}

    private final ReservationRepository reservations;
    private final CabinRepository cabins;
    private final StayCalendar calendar;
    private final PricingPolicy pricing;
    private final Clock clock;
    private final Object lock = new Object();

    public ReservationService(ReservationRepository reservations, CabinRepository cabins,
                              StayCalendar calendar, PricingPolicy pricing, Clock clock) {
        this.reservations = reservations;
        this.cabins = cabins;
        this.calendar = calendar;
        this.pricing = pricing;
        this.clock = clock;
    }

    /**
     * Safe to repeat: the id is the key, so a retry finds the first result instead of booking
     * again. The whole find-check-save runs under one lock, so two concurrent requests cannot
     * both pass the overlap check. In-process only: does not coordinate across instances.
     */
    public Result reserve(UUID id, ReservationRequest request) {
        var terms = request.toTerms();
        synchronized (lock) {
            return reservations.findById(id)
                    .map(existing -> repeat(existing, terms))
                    .orElseGet(() -> create(id, terms));
        }
    }

    public ReservationResponse get(UUID id) {
        return ReservationResponse.from(find(id));
    }

    public List<ReservationResponse> list(Long cabinId) {
        var found = cabinId == null ? reservations.findAll() : reservations.findByCabinId(cabinId);
        return found.stream()
                .sorted(Comparator.comparing(ReservationService::bookedAt))
                .map(ReservationResponse::from)
                .toList();
    }

    public void cancel(UUID id) {
        synchronized (lock) {
            reservations.save(find(id).cancel(clock.instant()));
        }
    }

    public List<ReservationEventResponse> history(UUID id) {
        return find(id).events().stream().map(ReservationEventResponse::from).toList();
    }

    private Result repeat(Reservation existing, StayTerms terms) {
        if (!existing.terms().equals(terms)) {
            throw new IdReusedException(existing.id());
        }
        return new Result(ReservationResponse.from(existing), false);
    }

    private Result create(UUID id, StayTerms terms) {
        var cabin = findCabin(terms.cabinId());
        checkCapacity(cabin, terms);
        checkCheckInNotPast(terms);
        checkAvailable(terms);
        var total = pricing.totalFor(cabin, terms.dates());
        var saved = reservations.save(Reservation.book(id, terms, total, clock.instant()));
        return new Result(ReservationResponse.from(saved), true);
    }

    private void checkCapacity(Cabin cabin, StayTerms terms) {
        if (terms.guests() > cabin.getSleeps()) {
            throw new BadRequestException(
                    "Cabin " + cabin.getId() + " sleeps " + cabin.getSleeps() + " guests");
        }
    }

    private void checkCheckInNotPast(StayTerms terms) {
        if (terms.dates().checkIn().isBefore(LocalDate.now(clock))) {
            throw new BadRequestException("Check-in cannot be in the past");
        }
    }

    private void checkAvailable(StayTerms terms) {
        if (calendar.isTaken(terms.cabinId(), terms.dates())) {
            throw new CabinUnavailableException(terms.cabinId());
        }
    }

    private Cabin findCabin(Long cabinId) {
        return cabins.findById(cabinId)
                .orElseThrow(() -> new NotFoundException("Cabin " + cabinId + " not found"));
    }

    private Reservation find(UUID id) {
        return reservations.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation " + id + " not found"));
    }

    private static Instant bookedAt(Reservation reservation) {
        return reservation.events().getFirst().at();
    }
}