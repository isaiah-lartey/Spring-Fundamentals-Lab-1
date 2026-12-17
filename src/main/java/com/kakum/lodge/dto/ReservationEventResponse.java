package com.kakum.lodge.dto;

import com.kakum.lodge.model.ReservationEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ReservationEventResponse(ReservationEvent.Type type, Instant at, Long cabinId,
                                       LocalDate checkIn, LocalDate checkOut, int guests,
                                       String guestName, String phone, BigDecimal totalPrice) {

    public static ReservationEventResponse from(ReservationEvent event) {
        var terms = event.terms();
        return new ReservationEventResponse(event.type(), event.at(), terms.cabinId(),
                terms.dates().checkIn(), terms.dates().checkOut(), terms.guests(),
                terms.guestName(), terms.phone(), event.totalPrice());
    }
}