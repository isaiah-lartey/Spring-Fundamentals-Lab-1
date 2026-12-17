package com.kakum.lodge.pricing;

import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.model.DateRange;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class FlatRatePricing implements PricingPolicy {

    @Override
    public BigDecimal totalFor(Cabin cabin, DateRange dates) {
        return cabin.getNightlyRate().multiply(BigDecimal.valueOf(dates.nights()));
    }
}