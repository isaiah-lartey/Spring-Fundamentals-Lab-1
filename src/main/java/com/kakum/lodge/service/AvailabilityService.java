package com.kakum.lodge.service;

import com.kakum.lodge.dto.AvailabilityResponse;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.DateRange;
import com.kakum.lodge.pricing.PricingPolicy;
import com.kakum.lodge.repository.CabinRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/** Read-only and advisory: a booking can still be refused if someone books in between. */
@Service
public class AvailabilityService {

    private final CabinRepository cabins;
    private final StayCalendar calendar;
    private final PricingPolicy pricing;

    public AvailabilityService(CabinRepository cabins, StayCalendar calendar,
                               PricingPolicy pricing) {
        this.cabins = cabins;
        this.calendar = calendar;
        this.pricing = pricing;
    }

    public AvailabilityResponse check(Long cabinId, LocalDate from, LocalDate to) {
        var cabin = cabins.findById(cabinId)
                .orElseThrow(() -> new NotFoundException("Cabin " + cabinId + " not found"));
        var dates = new DateRange(from, to);
        var available = !calendar.isTaken(cabinId, dates);
        var total = available ? pricing.totalFor(cabin, dates) : null;
        return new AvailabilityResponse(
                cabinId, from, to, available, total, occupiedAfter(cabinId, from));
    }

    private List<AvailabilityResponse.Range> occupiedAfter(Long cabinId, LocalDate from) {
        return calendar.occupiedRanges(cabinId).stream()
                .filter(range -> range.checkOut().isAfter(from))
                .map(AvailabilityResponse.Range::from)
                .toList();
    }
}