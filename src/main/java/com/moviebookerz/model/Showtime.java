package com.moviebookerz.model;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A single screening, owning its own auditorium of seats.
 *
 * <p>The house is 11 rows (A-K) of 12, laid out as a 10-seat main block plus a
 * 2-seat side block across an aisle — the arrangement in the design. Rows are
 * banded into tiers: A-F regular, G and K club, H lounge, I-J VIP.
 *
 * <p>The {@code priceMultiplier} makes matinees cheaper and prime-time
 * screenings dearer; it stacks with the seat's own {@link SeatTier} multiplier.
 */
public class Showtime {

    public static final char FIRST_ROW = 'A';
    public static final char LAST_ROW = 'K';
    public static final int SEATS_PER_ROW = 12;
    /** Seats after this number sit across the aisle in the side block. */
    public static final int MAIN_BLOCK_SEATS = 10;

    private final int id;
    private final int movieId;
    private final String theatre;
    private final String screen;
    private final String format;
    private final LocalDateTime startsAt;
    private final double priceMultiplier;
    private final Map<String, Seat> seats = new LinkedHashMap<>();

    public Showtime(int id, int movieId, String theatre, String screen, String format,
                    LocalDateTime startsAt, double priceMultiplier) {
        this.id = id;
        this.movieId = movieId;
        this.theatre = theatre;
        this.screen = screen;
        this.format = format;
        this.startsAt = startsAt;
        this.priceMultiplier = priceMultiplier;
        for (char row = FIRST_ROW; row <= LAST_ROW; row++) {
            SeatTier tier = tierForRow(row);
            for (int number = 1; number <= SEATS_PER_ROW; number++) {
                Seat seat = new Seat(row, number, tier);
                seats.put(seat.getLabel(), seat);
            }
        }
    }

    private static SeatTier tierForRow(char row) {
        return switch (row) {
            case 'G', 'K' -> SeatTier.CLUB;
            case 'H' -> SeatTier.LOUNGE;
            case 'I', 'J' -> SeatTier.VIP;
            default -> SeatTier.REGULAR;
        };
    }

    public int getId() {
        return id;
    }

    public int getMovieId() {
        return movieId;
    }

    public String getTheatre() {
        return theatre;
    }

    public String getScreen() {
        return screen;
    }

    public String getFormat() {
        return format;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public LocalDateTime getEndsAt(int durationMins) {
        return startsAt.plusMinutes(durationMins);
    }

    public double getPriceMultiplier() {
        return priceMultiplier;
    }

    public Seat seat(String label) {
        return seats.get(label);
    }

    public Collection<Seat> allSeats() {
        return seats.values();
    }

    public int availableSeatCount() {
        return (int) seats.values().stream().filter(s -> !s.isBooked()).count();
    }

    public int totalSeatCount() {
        return seats.size();
    }
}
