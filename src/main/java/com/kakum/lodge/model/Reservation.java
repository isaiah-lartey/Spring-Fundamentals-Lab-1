package com.kakum.lodge.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/** An immutable reservation. Its history is the single source of its current state. */
public record Reservation(UUID id, List<ReservationEvent> events) {

    public Reservation {
        events = List.copyOf(events);
    }

    public static Reservation book(UUID id, StayTerms terms, BigDecimal totalPrice, Instant at) {
        var created = new ReservationEvent(ReservationEvent.Type.CREATED, at, terms, totalPrice);
        return new Reservation(id, List.of(created));
    }

    public Reservation cancel(Instant at) {
        if (!isActive()) {
            return this;
        }
        var cancelled = new ReservationEvent(
                ReservationEvent.Type.CANCELLED, at, terms(), totalPrice());
        return new Reservation(id, Stream.concat(events.stream(), Stream.of(cancelled)).toList());
    }

    public StayTerms terms() {
        return events.getLast().terms();
    }

    public BigDecimal totalPrice() {
        return events.getLast().totalPrice();
    }

    public ReservationStatus status() {
        return events.getLast().type() == ReservationEvent.Type.CANCELLED
                ? ReservationStatus.CANCELLED
                : ReservationStatus.CONFIRMED;
    }

    public boolean isActive() {
        return status() == ReservationStatus.CONFIRMED;
    }
}