package com.kakum.lodge.repository;

import com.kakum.lodge.model.Reservation;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class ReservationRepository {

    private final Map<UUID, Reservation> store = new ConcurrentHashMap<>();

    public Optional<Reservation> findById(UUID id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Reservation> findAll() {
        return List.copyOf(store.values());
    }

    public List<Reservation> findByCabinId(Long cabinId) {
        return store.values().stream()
                .filter(reservation -> reservation.terms().cabinId().equals(cabinId))
                .toList();
    }

    public Reservation save(Reservation reservation) {
        store.put(reservation.id(), reservation);
        return reservation;
    }
}