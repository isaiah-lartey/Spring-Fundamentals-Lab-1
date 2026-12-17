package com.kakum.lodge.controller;

import com.kakum.lodge.dto.ReservationEventResponse;
import com.kakum.lodge.dto.ReservationRequest;
import com.kakum.lodge.dto.ReservationResponse;
import com.kakum.lodge.service.ReservationService;
import com.kakum.lodge.web.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Tag(name = "Reservations",
        description = "Retry-safe booking. The client chooses the reservation id and reuses it "
                + "when it retries.")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @Operation(summary = "Book a cabin (safe to retry)",
            description = "The client chooses the id (a UUID) and reuses it on every retry. "
                    + "The first request creates the reservation (201). The same id with the same "
                    + "body returns the stored reservation (200) and changes nothing. The same id "
                    + "with a different body is refused (409). A stay runs from checkIn up to, "
                    + "but not including, checkOut, so it may start on the day another ends. "
                    + "The server sets the total price.")
    @ApiResponse(responseCode = "201", description = "Reservation created. Location points to it.",
            content = @Content(schema = @Schema(implementation = ReservationResponse.class)))
    @ApiResponse(responseCode = "200",
            description = "Same id, same body: the stored reservation is returned and nothing "
                    + "new is created.",
            content = @Content(schema = @Schema(implementation = ReservationResponse.class)))
    @ApiResponse(responseCode = "400",
            description = "Invalid input (fields listed), check-out not after check-in, check-in "
                    + "in the past, stay over 365 nights, more guests than the cabin sleeps, or "
                    + "a malformed body or id.",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Unknown cabin.",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409",
            description = "The dates overlap an existing reservation or booking, or the id was "
                    + "already used for a different request.",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PutMapping("/{id}")
    public ResponseEntity<ReservationResponse> reserve(
            @PathVariable UUID id, @Valid @RequestBody ReservationRequest request) {
        var result = service.reserve(id, request);
        if (result.created()) {
            URI location = ServletUriComponentsBuilder.fromCurrentRequest().build().toUri();
            return ResponseEntity.created(location).body(result.reservation());
        }
        return ResponseEntity.ok(result.reservation());
    }

    @Operation(summary = "List reservations",
            description = "Reservations only; bookings made through /api/bookings are not "
                    + "included. Filter by cabinId, or omit it for all.")
    @ApiResponse(responseCode = "200", description = "Reservations in the order they were booked.",
            content = @Content(array = @ArraySchema(
                    schema = @Schema(implementation = ReservationResponse.class))))
    @GetMapping
    public List<ReservationResponse> list(@RequestParam(required = false) Long cabinId) {
        return service.list(cabinId);
    }

    @Operation(summary = "Fetch one reservation")
    @ApiResponse(responseCode = "200", description = "The reservation, including cancelled ones.",
            content = @Content(schema = @Schema(implementation = ReservationResponse.class)))
    @ApiResponse(responseCode = "400", description = "The id is not a valid UUID.",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Unknown reservation.",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @GetMapping("/{id}")
    public ReservationResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @Operation(summary = "Cancel a reservation",
            description = "The record is kept and marked CANCELLED, and its history gains an "
                    + "event. Repeating the request changes nothing.")
    @ApiResponse(responseCode = "204", description = "Cancelled. Also returned on a repeat.")
    @ApiResponse(responseCode = "400", description = "The id is not a valid UUID.",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Unknown reservation.",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@PathVariable UUID id) {
        service.cancel(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Reservation history",
            description = "Every event in order, each with the terms and price as they were at "
                    + "that moment. Reservations only; /api/bookings keeps no history.")
    @ApiResponse(responseCode = "200", description = "The events, oldest first.",
            content = @Content(array = @ArraySchema(
                    schema = @Schema(implementation = ReservationEventResponse.class))))
    @ApiResponse(responseCode = "400", description = "The id is not a valid UUID.",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Unknown reservation.",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @GetMapping("/{id}/history")
    public List<ReservationEventResponse> history(@PathVariable UUID id) {
        return service.history(id);
    }
}