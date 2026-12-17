package com.kakum.lodge.exception;

import java.util.UUID;

public class IdReusedException extends ConflictException {
    public IdReusedException(UUID id) {
        super("Reservation id " + id + " was already used for a different booking");
    }
}