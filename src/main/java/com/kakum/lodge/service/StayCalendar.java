package com.kakum.lodge.service;

import com.kakum.lodge.model.DateRange;
import com.kakum.lodge.model.Reservation;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.ReservationRepository;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Domain collaborator that reads both {@code ReservationRepository} and
 * {@code BookingRepository} to answer "when is this cabin taken?".
 * Not a service: it holds no rules beyond date-range overlap and no state.
 */
@Component
public class StayCalendar {

    private final ReservationRepository reservations;
    private final BookingRepository bookings;

    public StayCalendar(ReservationRepository reservations, BookingRepository bookings) {
        this.reservations = reservations;
        this.bookings = bookings;
    }

    public boolean isTaken(Long cabinId, DateRange dates) {
        return occupiedRanges(cabinId).stream().anyMatch(dates::overlaps);
    }

    public List<DateRange> occupiedRanges(Long cabinId) {
        return Stream.concat(activeReservationRanges(cabinId), bookingRanges(cabinId))
                .sorted(Comparator.comparing(DateRange::checkIn))
                .toList();
    }

    private Stream<DateRange> activeReservationRanges(Long cabinId) {
        return reservations.findByCabinId(cabinId).stream()
                .filter(Reservation::isActive)
                .map(reservation -> reservation.terms().dates());
    }

    private Stream<DateRange> bookingRanges(Long cabinId) {
        return bookings.findByCabinId(cabinId).stream()
                .map(booking -> new DateRange(booking.getCheckIn(), booking.getCheckOut()));
    }
}