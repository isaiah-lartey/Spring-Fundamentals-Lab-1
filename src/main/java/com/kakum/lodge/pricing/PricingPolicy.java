package com.kakum.lodge.pricing;

import com.kakum.lodge.model.Cabin;
import com.kakum.lodge.model.DateRange;

import java.math.BigDecimal;

/** Decides the total price of a stay. Seasonal pricing replaces the one implementation. */
public interface PricingPolicy {

    BigDecimal totalFor(Cabin cabin, DateRange dates);
}