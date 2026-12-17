package com.kakum.lodge.model;

import com.kakum.lodge.exception.BadRequestException;

/** What the guest asked for. Two requests with equal terms are the same booking. */
public record StayTerms(Long cabinId, DateRange dates, int guests, String guestName,
                        String phone) {

    private static final int MAX_NIGHTS = 365;

    public StayTerms {
        if (cabinId == null) {
            throw new BadRequestException("cabinId is required");
        }
        if (dates == null) {
            throw new BadRequestException("dates are required");
        }
        if (dates.nights() > MAX_NIGHTS) {
            throw new BadRequestException("A stay cannot exceed " + MAX_NIGHTS + " nights");
        }
    }
}