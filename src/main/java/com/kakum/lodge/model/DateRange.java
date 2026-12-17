package com.kakum.lodge.model;

import com.kakum.lodge.exception.BadRequestException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** A stay from check-in up to, but not including, check-out. */
public record DateRange(LocalDate checkIn, LocalDate checkOut) {

    public DateRange {
        if (checkIn == null || checkOut == null) {
            throw new BadRequestException("checkIn and checkOut are required");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BadRequestException("Check-out must be after check-in");
        }
    }

    public long nights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public boolean overlaps(DateRange other) {
        return checkIn.isBefore(other.checkOut) && other.checkIn.isBefore(checkOut);
    }
}