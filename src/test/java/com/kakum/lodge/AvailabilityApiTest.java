package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static com.kakum.lodge.ReservationFixtures.ID;
import static com.kakum.lodge.ReservationFixtures.STANDARD_BODY;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AvailabilityApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void aFreeRangeIsAvailableWithItsTotalPrice() throws Exception {
        check(3, "2027-01-08", "2027-01-11")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.totalPrice").value(3600.00))
                .andExpect(jsonPath("$.occupied.length()").value(0));
    }

    @Test
    void aRangeTakenByAReservationIsUnavailableWithNoPrice() throws Exception {
        mockMvc.perform(put("/api/reservations/{id}", ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(STANDARD_BODY)).andExpect(status().isCreated());

        check(3, "2027-01-10", "2027-01-12")
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.totalPrice").isEmpty())
                .andExpect(jsonPath("$.occupied[0].checkIn").value("2027-01-08"));
    }

    @Test
    void showsFrontDeskBookingsAsOccupied() throws Exception {
        check(2, "2026-12-01", "2026-12-05")
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.occupied.length()").value(1))
                .andExpect(jsonPath("$.occupied[0].checkIn").value("2026-12-20"));
    }

    @Test
    void theCheckOutDayOfAnotherStayIsAvailable() throws Exception {
        check(2, "2026-12-23", "2026-12-25")
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void reportsAnUnknownCabinAsNotFound() throws Exception {
        check(99, "2027-01-08", "2027-01-11")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Cabin 99 not found"));
    }

    @Test
    void refusesAToThatIsNotAfterFromWith400() throws Exception {
        check(3, "2027-01-08", "2027-01-08")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Check-out must be after check-in"));
    }

    @Test
    void refusesAMissingDateWith400() throws Exception {
        mockMvc.perform(get("/api/cabins/{cabinId}/availability", 3).param("from", "2027-01-08"))
                .andExpect(status().isBadRequest());
    }

    private ResultActions check(int cabinId, String from, String to) throws Exception {
        return mockMvc.perform(get("/api/cabins/{cabinId}/availability", cabinId)
                .param("from", from)
                .param("to", to));
    }
}