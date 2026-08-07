package com.moviebookerz.service;

/** Requested movie, showtime, seat or booking does not exist. Maps to 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
