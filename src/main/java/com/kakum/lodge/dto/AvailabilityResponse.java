package com.kakum.lodge.dto;

import com.kakum.lodge.model.DateRange;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** totalPrice is null when the range is not available. */
public record AvailabilityResponse(Long cabinId, LocalDate from, LocalDate to, boolean available,
                                   BigDecimal totalPrice, List<Range> occupied) {

    public record Range(LocalDate checkIn, LocalDate checkOut) {

        public static Range from(DateRange dates) {
            return new Range(dates.checkIn(), dates.checkOut());
        }
    }
}