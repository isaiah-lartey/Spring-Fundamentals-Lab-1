package com.kakum.lodge.exception;

public class CabinUnavailableException extends ConflictException {
    public CabinUnavailableException(Long cabinId) {
        super("Cabin " + cabinId + " is already booked for those dates");
    }
}