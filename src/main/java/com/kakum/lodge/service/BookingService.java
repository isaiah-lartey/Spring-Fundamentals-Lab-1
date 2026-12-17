package com.kakum.lodge.service;

import com.kakum.lodge.dto.BookingRequest;
import com.kakum.lodge.dto.BookingResponse;
import com.kakum.lodge.exception.BadRequestException;
import com.kakum.lodge.exception.NotFoundException;
import com.kakum.lodge.model.Booking;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.repository.CabinRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BookingService {

    private final BookingRepository bookings;
    private final CabinRepository cabins;

    public BookingService(BookingRepository bookings, CabinRepository cabins) {
        this.bookings = bookings;
        this.cabins = cabins;
    }

    public List<BookingResponse> list(Long cabinId) {
        List<Booking> found = cabinId == null ? bookings.findAll() : bookings.findByCabinId(cabinId);
        return found.stream().map(BookingService::toResponse).toList();
    }

    public BookingResponse get(Long id) { return toResponse(find(id)); }

    public BookingResponse create(BookingRequest request) {
        checkRequest(request);
        Booking saved = bookings.save(new Booking(null, request.cabinId(), request.checkIn(), request.checkOut(),
                request.guests(), request.guestName(), request.phone()));
        return toResponse(saved);
    }

    public BookingResponse update(Long id, BookingRequest request) {
        find(id);
        checkRequest(request);
        Booking saved = bookings.save(new Booking(id, request.cabinId(), request.checkIn(), request.checkOut(),
                request.guests(), request.guestName(), request.phone()));
        return toResponse(saved);
    }

    private void checkRequest(BookingRequest request) {
        if (!cabins.existsById(request.cabinId())) {
            throw new NotFoundException("Cabin " + request.cabinId() + " not found");
        }
        if (!request.checkOut().isAfter(request.checkIn())) {
            throw new BadRequestException("Check-out must be after check-in");
        }
    }

    public void delete(Long id) {
        find(id);
        bookings.deleteById(id);
    }

    private Booking find(Long id) {
        return bookings.findById(id).orElseThrow(() -> new NotFoundException("Booking " + id + " not found"));
    }

    static BookingResponse toResponse(Booking b) {
        return new BookingResponse(b.getId(), b.getCabinId(), b.getCheckIn(), b.getCheckOut(),
                b.getGuests(), b.getGuestName(), b.getPhone());
    }
}
