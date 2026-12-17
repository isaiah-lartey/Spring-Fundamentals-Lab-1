package com.kakum.lodge.pricing;

import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.model.DateRange;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FlatRatePricingTest {

    private final PricingPolicy pricing = new FlatRatePricing();
    private final Cabin forestFamily = new Cabin(3L, "Forest Family", 6, new BigDecimal("1200.00"));

    @Test
    void multipliesTheNightlyRateByTheNights() {
        var total = pricing.totalFor(forestFamily, range("2027-01-08", "2027-01-11"));

        assertEquals(new BigDecimal("3600.00"), total);
    }

    @Test
    void chargesOneNightForAOneNightStay() {
        var total = pricing.totalFor(forestFamily, range("2027-01-08", "2027-01-09"));

        assertEquals(new BigDecimal("1200.00"), total);
    }

    private static DateRange range(String checkIn, String checkOut) {
        return new DateRange(LocalDate.parse(checkIn), LocalDate.parse(checkOut));
    }
}