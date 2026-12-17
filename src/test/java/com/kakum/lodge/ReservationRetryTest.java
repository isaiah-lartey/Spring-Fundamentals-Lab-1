package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

import static com.kakum.lodge.ReservationFixtures.ID;
import static com.kakum.lodge.ReservationFixtures.STANDARD_BODY;
import static com.kakum.lodge.ReservationFixtures.body;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ReservationRetryTest {

    private static final int THREADS = 8;
    private static final int ROUNDS = 50;
    private static final LocalDate FIRST_NIGHT = LocalDate.parse("2027-03-01");

    @Autowired
    private MockMvc mockMvc;

    @Test
    void repeatingTheSameRequestReturns200AndCreatesNothing() throws Exception {
        var first = putReservation(ID, STANDARD_BODY).andExpect(status().isCreated()).andReturn();
        var second = putReservation(ID, STANDARD_BODY).andExpect(status().isOk()).andReturn();

        assertEquals(first.getResponse().getContentAsString(),
                second.getResponse().getContentAsString());
        mockMvc.perform(get("/api/reservations")).andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/reservations/{id}/history", ID))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void reusingAnIdForDifferentTermsReturns409AndChangesNothing() throws Exception {
        putReservation(ID, STANDARD_BODY).andExpect(status().isCreated());

        putReservation(ID, body(3L, "2027-01-08", "2027-01-12", 2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Reservation id " + ID + " was already used for a different booking"));
        mockMvc.perform(get("/api/reservations/{id}", ID))
                .andExpect(jsonPath("$.checkOut").value("2027-01-11"));
    }

    @Test
    void retryingACancelledReservationReturns200WithoutRevivingIt() throws Exception {
        putReservation(ID, STANDARD_BODY).andExpect(status().isCreated());
        mockMvc.perform(delete("/api/reservations/{id}", ID)).andExpect(status().isNoContent());

        putReservation(ID, STANDARD_BODY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mockMvc.perform(get("/api/reservations/{id}/history", ID))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void simultaneousRetriesCreateExactlyOneReservationPerRound() throws Exception {
        try (var executor = Executors.newFixedThreadPool(THREADS)) {
            for (var round = 0; round < ROUNDS; round++) {
                var id = UUID.randomUUID().toString();

                var statuses = putConcurrently(executor, attempt -> id, windowFor(round));

                assertEquals(1, count(statuses, 201), "created in round " + round);
                assertEquals(THREADS - 1, count(statuses, 200), "repeats in round " + round);
            }
        }

        mockMvc.perform(get("/api/reservations")).andExpect(jsonPath("$.length()").value(ROUNDS));
    }

    @Test
    void simultaneousBookingsOfTheSameDatesHaveExactlyOneWinner() throws Exception {
        try (var executor = Executors.newFixedThreadPool(THREADS)) {
            for (var round = 0; round < ROUNDS; round++) {
                var statuses = putConcurrently(
                        executor, attempt -> UUID.randomUUID().toString(), windowFor(round));

                assertEquals(1, count(statuses, 201), "created in round " + round);
                assertEquals(THREADS - 1, count(statuses, 409), "refused in round " + round);
            }
        }

        mockMvc.perform(get("/api/reservations")).andExpect(jsonPath("$.length()").value(ROUNDS));
    }

    private List<Integer> putConcurrently(
            ExecutorService executor, IntFunction<String> idForAttempt, String body)
            throws Exception {
        var start = new CountDownLatch(1);
        var attempts = IntStream.range(0, THREADS)
                .mapToObj(attempt -> executor.submit(() -> {
                    start.await();
                    return putReservation(idForAttempt.apply(attempt), body)
                            .andReturn().getResponse().getStatus();
                }))
                .toList();
        start.countDown();

        var statuses = new ArrayList<Integer>();
        for (var attempt : attempts) {
            statuses.add(attempt.get());
        }
        return statuses;
    }

    private static String windowFor(int round) {
        var checkIn = FIRST_NIGHT.plusDays(2L * round);
        return body(3L, checkIn.toString(), checkIn.plusDays(1).toString(), 2);
    }

    private static long count(List<Integer> statuses, int code) {
        return statuses.stream().filter(status -> status == code).count();
    }

    private ResultActions putReservation(String id, String body) throws Exception {
        return mockMvc.perform(put("/api/reservations/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}