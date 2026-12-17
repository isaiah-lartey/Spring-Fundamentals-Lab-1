package com.kakum.lodge.dto;

import com.kakum.lodge.model.Reservation;
import com.kakum.lodge.model.ReservationStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ReservationResponse(UUID id, Long cabinId, LocalDate checkIn, LocalDate checkOut,
                                  int guests, String guestName, String phone, int nights,
                                  BigDecimal totalPrice, ReservationStatus status) {

    public static ReservationResponse from(Reservation reservation) {
        var terms = reservation.terms();
        var dates = terms.dates();
        return new ReservationResponse(reservation.id(), terms.cabinId(), dates.checkIn(),
                dates.checkOut(), terms.guests(), terms.guestName(), terms.phone(),
                (int) dates.nights(), reservation.totalPrice(), reservation.status());
    }
}