package com.kakum.lodge.model;

import java.math.BigDecimal;
import java.time.Instant;

/** One history entry, with the terms and price as they were at that moment. */
public record ReservationEvent(Type type, Instant at, StayTerms terms, BigDecimal totalPrice) {

    public enum Type {
        CREATED,
        CANCELLED
    }
}