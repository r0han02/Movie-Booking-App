package com.moviebookerz.model;

/**
 * One seat in one showtime's auditorium. Mutable: {@code booked} flips as
 * customers book and cancel. All mutation goes through
 * {@link com.moviebookerz.service.MovieStore}, which holds a lock around it.
 */
public class Seat {

    private final String label;
    private final char row;
    private final int number;
    private final SeatTier tier;
    private boolean booked;

    public Seat(char row, int number, SeatTier tier) {
        this.row = row;
        this.number = number;
        this.tier = tier;
        this.label = row + String.valueOf(number);
    }

    public String getLabel() {
        return label;
    }

    public char getRow() {
        return row;
    }

    public int getNumber() {
        return number;
    }

    public SeatTier getTier() {
        return tier;
    }

    public boolean isBooked() {
        return booked;
    }

    public void setBooked(boolean booked) {
        this.booked = booked;
    }
}
