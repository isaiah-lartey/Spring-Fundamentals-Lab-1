package com.kakum.lodge.controller;

import com.kakum.lodge.dto.AvailabilityResponse;
import com.kakum.lodge.service.AvailabilityService;
import com.kakum.lodge.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "Availability",
        description = "Read-only check of a cabin's dates. Advisory: a booking can still be "
                + "refused with 409.")
@RestController
@RequestMapping("/api/cabins/{cabinId}/availability")
public class AvailabilityController {

    private final AvailabilityService service;

    public AvailabilityController(AvailabilityService service) {
        this.service = service;
    }

    @Operation(summary = "Check a cabin's availability for a date range",
            description = "Returns whether the range is free, the total price when it is, and "
                    + "the cabin's occupied ranges (reservations and bookings) that end after "
                    + "'from'. Dates are yyyy-MM-dd; 'to' is the check-out day.")
    @ApiResponse(responseCode = "200", description = "Availability. totalPrice is null when taken.",
            content = @Content(schema = @Schema(implementation = AvailabilityResponse.class)))
    @ApiResponse(responseCode = "400",
            description = "'to' is not after 'from' (ApiError body). Missing or malformed dates "
                    + "return Spring's default error body instead.",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Unknown cabin.",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @GetMapping
    public AvailabilityResponse check(
            @PathVariable Long cabinId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.check(cabinId, from, to);
    }
}