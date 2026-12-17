package com.kakum.lodge;

final class ReservationFixtures {

    static final String ID = "11111111-1111-1111-1111-111111111111";
    static final String OTHER_ID = "22222222-2222-2222-2222-222222222222";
    static final String STANDARD_BODY = body(3L, "2027-01-08", "2027-01-11", 2);

    private ReservationFixtures() {
    }

    static String body(long cabinId, String checkIn, String checkOut, int guests) {
        return """
                {"cabinId":%d,"checkIn":"%s","checkOut":"%s","guests":%d,
                 "guestName":"Nana Asante","phone":"0277001122"}
                """.formatted(cabinId, checkIn, checkOut, guests);
    }
}