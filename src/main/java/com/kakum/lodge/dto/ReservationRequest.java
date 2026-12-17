package com.kakum.lodge.dto;

import com.kakum.lodge.model.DateRange;
import com.kakum.lodge.model.StayTerms;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record ReservationRequest(
        @NotNull Long cabinId,
        @NotNull LocalDate checkIn,
        @NotNull LocalDate checkOut,
        @Min(1) int guests,
        @NotBlank String guestName,
        @NotBlank String phone) {

    public StayTerms toTerms() {
        return new StayTerms(cabinId, new DateRange(checkIn, checkOut), guests, guestName, phone);
    }
}