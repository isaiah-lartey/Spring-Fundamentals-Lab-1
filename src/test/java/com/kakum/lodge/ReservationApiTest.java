package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static com.kakum.lodge.ReservationFixtures.ID;
import static com.kakum.lodge.ReservationFixtures.OTHER_ID;
import static com.kakum.lodge.ReservationFixtures.STANDARD_BODY;
import static com.kakum.lodge.ReservationFixtures.body;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ReservationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsAReservationPricedByTheServer() throws Exception {
        putReservation(ID, STANDARD_BODY)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/reservations/" + ID)))
                .andExpect(jsonPath("$.id").value(ID))
                .andExpect(jsonPath("$.nights").value(3))
                .andExpect(jsonPath("$.totalPrice").value(3600.00))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void getsAReservation() throws Exception {
        book(ID, STANDARD_BODY);

        mockMvc.perform(get("/api/reservations/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guestName").value("Nana Asante"));
    }

    @Test
    void reportsAnUnknownReservationAsNotFound() throws Exception {
        mockMvc.perform(get("/api/reservations/{id}", ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Reservation " + ID + " not found"));
    }

    @Test
    void refusesAnUnknownCabinWith404() throws Exception {
        putReservation(ID, body(99L, "2027-01-08", "2027-01-11", 2))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Cabin 99 not found"));
    }

    @Test
    void refusesMoreGuestsThanTheCabinSleepsWith400() throws Exception {
        putReservation(ID, body(1L, "2027-01-08", "2027-01-11", 3))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Cabin 1 sleeps 2 guests"));
    }

    @Test
    void refusesACheckOutThatIsNotAfterCheckInWith400() throws Exception {
        putReservation(ID, body(3L, "2027-01-08", "2027-01-08", 2))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Check-out must be after check-in"));
    }

    @Test
    void refusesAStayOverAYearWith400() throws Exception {
        putReservation(ID, body(3L, "2027-01-01", "2028-01-02", 2))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A stay cannot exceed 365 nights"));
    }

    @Test
    void listsEachInvalidFieldWith400() throws Exception {
        putReservation(ID, "{\"cabinId\":3,\"guests\":0,\"guestName\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.checkIn").exists())
                .andExpect(jsonPath("$.fields.checkOut").exists())
                .andExpect(jsonPath("$.fields.guests").exists())
                .andExpect(jsonPath("$.fields.guestName").exists())
                .andExpect(jsonPath("$.fields.phone").exists());
    }

    @Test
    void refusesAnIdThatIsNotAUuidWith400() throws Exception {
        putReservation("not-a-uuid", STANDARD_BODY).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @CsvSource({
        "3, 2027-01-05, 2027-01-08, 201",
        "3, 2027-01-11, 2027-01-14, 201",
        "3, 2027-01-07, 2027-01-09, 409",
        "3, 2027-01-10, 2027-01-12, 409",
        "2, 2026-12-18, 2026-12-20, 201",
        "2, 2026-12-23, 2026-12-25, 201",
        "2, 2026-12-19, 2026-12-21, 409",
        "2, 2026-12-22, 2026-12-24, 409"
    })
    void decidesOverlapAtTheEdgesOfAnExistingStay(
            long cabinId, String checkIn, String checkOut, int expectedStatus) throws Exception {
        book(ID, STANDARD_BODY);

        putReservation(OTHER_ID, body(cabinId, checkIn, checkOut, 2))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void explainsAnOverlapWith409() throws Exception {
        book(ID, STANDARD_BODY);

        putReservation(OTHER_ID, body(3L, "2027-01-10", "2027-01-12", 2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cabin 3 is already booked for those dates"));
    }

        @Test
    void refusesACheckInInThePastWith400() throws Exception {
        putReservation(ID, body(3L, "2020-01-01", "2020-01-04", 2))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Check-in cannot be in the past"));
    }

    @Test
    void frontDeskWritesSkipTheReservationOverlapCheck() throws Exception {
        book(ID, STANDARD_BODY);

        String bookingBody = """
                {"cabinId":3,"checkIn":"2027-01-09","checkOut":"2027-01-12","guests":2,
                 "guestName":"Front Desk","phone":"0244111222"}
                """;
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingBody))
                .andExpect(status().isCreated());
    }

    @Test
    void cancellingKeepsTheRecordAndItsHistory() throws Exception {
        book(ID, STANDARD_BODY);

        mockMvc.perform(delete("/api/reservations/{id}", ID)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/reservations/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mockMvc.perform(get("/api/reservations/{id}/history", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("CREATED"))
                .andExpect(jsonPath("$[1].type").value("CANCELLED"));
    }

    @Test
    void cancellingTwiceReturns204AndAddsNoSecondEvent() throws Exception {
        book(ID, STANDARD_BODY);

        mockMvc.perform(delete("/api/reservations/{id}", ID)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/reservations/{id}", ID)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/reservations/{id}/history", ID))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void cancellingFreesTheDatesForANewReservation() throws Exception {
        book(ID, STANDARD_BODY);
        mockMvc.perform(delete("/api/reservations/{id}", ID));

        putReservation(OTHER_ID, STANDARD_BODY).andExpect(status().isCreated());
    }

    @Test
    void reportsCancellingAnUnknownReservationAsNotFound() throws Exception {
        mockMvc.perform(delete("/api/reservations/{id}", ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Reservation " + ID + " not found"));
    }

    @Test
    void reportsHistoryOfAnUnknownReservationAsNotFound() throws Exception {
        mockMvc.perform(get("/api/reservations/{id}/history", ID))
                .andExpect(status().isNotFound());
    }

    @Test
    void listsReservationsAndFiltersByCabin() throws Exception {
        book(ID, STANDARD_BODY);
        book(OTHER_ID, body(2L, "2027-01-08", "2027-01-11", 2));

        mockMvc.perform(get("/api/reservations"))
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/reservations").param("cabinId", "3"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].cabinId").value(3));
    }

    @Test
    void leavesOutBookingsMadeThroughTheOlderEndpoint() throws Exception {
        mockMvc.perform(get("/api/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private void book(String id, String body) throws Exception {
        putReservation(id, body).andExpect(status().is2xxSuccessful());
    }

    private ResultActions putReservation(String id, String body) throws Exception {
        return mockMvc.perform(put("/api/reservations/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}