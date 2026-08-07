package com.moviebookerz.service;

import java.util.List;

/**
 * At least one requested seat was already taken by the time the booking
 * acquired the lock. Maps to 409 Conflict.
 */
public class SeatUnavailableException extends RuntimeException {

    private final List<String> seatLabels;

    public SeatUnavailableException(List<String> seatLabels) {
        super("Already booked: " + String.join(", ", seatLabels));
        this.seatLabels = List.copyOf(seatLabels);
    }

    public List<String> getSeatLabels() {
        return seatLabels;
    }
}
