package com.moviebookerz.service;

import com.moviebookerz.model.Booking;
import com.moviebookerz.model.Movie;
import com.moviebookerz.model.Seat;
import com.moviebookerz.model.Showtime;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The whole application state, held in memory. Everything resets when the
 * process restarts, exactly like the original console app did.
 *
 * <p>Every public method is {@code synchronized} on this instance. That matters
 * most for {@link #book}: availability is re-checked <em>inside</em> the lock,
 * so two concurrent requests for the same seat produce one success and one
 * {@link SeatUnavailableException} rather than a double booking.
 */
@Service
public class MovieStore {

    public static final String THEATRE = "Bookerz Cineplex";

    /** Seat counts the original console app shipped with, kept as a nod to it. */
    private static final int[] LEGACY_AVAILABLE_SEATS = {10, 8, 12, 15};

    private static final String REFERENCE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final Map<Integer, Movie> movies = new LinkedHashMap<>();
    private final Map<Integer, Showtime> showtimes = new LinkedHashMap<>();
    private final Map<String, Booking> bookings = new LinkedHashMap<>();

    @PostConstruct
    synchronized void seed() {
        movies.put(1, new Movie(1, "Inception", "Sci-Fi", "Sci-Fi • Action • Thriller", 148, "12A",
                "A thief who steals corporate secrets through dream-sharing technology is given "
                        + "the inverse task: plant an idea into a CEO's mind.",
                12.00, "inception", "🌀", 2010, "16th July 2010",
                "Christopher Nolan", "Christopher Nolan", "Hans Zimmer",
                "Leonardo DiCaprio, Joseph Gordon-Levitt, Elliot Page, Tom Hardy, Ken Watanabe, "
                        + "Cillian Murphy and Michael Caine.",
                "English, Hindi, Tamil, Telugu", 5));
        movies.put(2, new Movie(2, "Avengers: Endgame", "Action", "Action • Adventure • Sci-Fi", 181, "12A",
                "After the devastating events of Infinity War, the remaining Avengers assemble "
                        + "once more to undo Thanos' snap and restore balance.",
                14.00, "endgame", "🛡️", 2019, "26th April 2019",
                "Anthony Russo • Joe Russo", "Christopher Markus • Stephen McFeely", "Alan Silvestri",
                "Robert Downey Jr., Chris Evans, Mark Ruffalo, Chris Hemsworth, "
                        + "Scarlett Johansson, Jeremy Renner and Josh Brolin.",
                "English, Hindi, Tamil, Telugu", 4));
        movies.put(3, new Movie(3, "Interstellar", "Sci-Fi", "Sci-Fi • Drama • Adventure", 169, "12A",
                "With Earth's crops failing, a team of explorers travels through a wormhole in "
                        + "search of a new home for humanity.",
                12.50, "interstellar", "🚀", 2014, "7th November 2014",
                "Christopher Nolan", "Jonathan Nolan • Christopher Nolan", "Hans Zimmer",
                "Matthew McConaughey, Anne Hathaway, Jessica Chastain, Michael Caine, "
                        + "Casey Affleck and Matt Damon.",
                "English, Hindi, Tamil", 5));
        movies.put(4, new Movie(4, "The Dark Knight", "Action", "Action • Crime • Drama", 152, "15",
                "Batman raises the stakes in his war on crime, but a rising criminal mastermind "
                        + "called the Joker plunges Gotham into anarchy.",
                11.00, "darkknight", "🦇", 2008, "18th July 2008",
                "Christopher Nolan", "Jonathan Nolan • Christopher Nolan", "Hans Zimmer • James Newton Howard",
                "Christian Bale, Heath Ledger, Aaron Eckhart, Michael Caine, "
                        + "Maggie Gyllenhaal and Gary Oldman.",
                "English, Hindi", 5));

        LocalDate today = LocalDate.now();
        int nextShowtimeId = 1;

        // {dayOffset, hour, minute, priceMultiplier x100}
        int[][][] schedule = {
                {{0, 13, 0, 85}, {0, 16, 45, 100}, {0, 20, 30, 125}, {1, 11, 30, 80}},
                {{0, 12, 30, 85}, {0, 16, 0, 100}, {0, 19, 45, 130}, {1, 10, 45, 80}},
                {{0, 14, 0, 90}, {0, 18, 15, 105}, {0, 21, 30, 125}},
                {{0, 13, 30, 85}, {0, 17, 0, 100}, {0, 20, 15, 120}, {1, 12, 0, 80}},
        };

        for (int movieIndex = 0; movieIndex < schedule.length; movieIndex++) {
            int movieId = movieIndex + 1;
            int[][] slots = schedule[movieIndex];
            for (int slotIndex = 0; slotIndex < slots.length; slotIndex++) {
                int[] slot = slots[slotIndex];
                LocalDateTime startsAt = LocalDateTime.of(
                        today.plusDays(slot[0]), LocalTime.of(slot[1], slot[2]));
                Showtime showtime = new Showtime(
                        nextShowtimeId, movieId,
                        THEATRE,
                        "Screen " + (((nextShowtimeId - 1) % 4) + 1),
                        slotIndex % 2 == 1 ? "3D" : "2D",
                        startsAt, slot[3] / 100.0);

                // The first screening of each movie reproduces the console app's
                // original seats-left figure; the rest get a plausible spread.
                int seatsToBook = slotIndex == 0
                        ? showtime.totalSeatCount() - LEGACY_AVAILABLE_SEATS[movieIndex]
                        : 18 + (nextShowtimeId * 7) % 25;
                preBook(showtime, seatsToBook, nextShowtimeId * 7919L);

                showtimes.put(nextShowtimeId, showtime);
                nextShowtimeId++;
            }
        }
    }

    /** Marks a deterministic scatter of seats as taken, so the map looks lived-in. */
    private void preBook(Showtime showtime, int seatsToBook, long seed) {
        List<Seat> pool = new ArrayList<>(showtime.allSeats());
        Collections.shuffle(pool, new Random(seed));
        for (int i = 0; i < seatsToBook && i < pool.size(); i++) {
            pool.get(i).setBooked(true);
        }
    }

    // ---------------------------------------------------------------- movies

    public synchronized List<Movie> findMovies(String query, String genre) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String g = genre == null ? "" : genre.trim();
        return movies.values().stream()
                .filter(m -> q.isEmpty()
                        || m.title().toLowerCase(Locale.ROOT).contains(q)
                        || m.genre().toLowerCase(Locale.ROOT).contains(q)
                        || m.synopsis().toLowerCase(Locale.ROOT).contains(q))
                .filter(m -> g.isEmpty() || g.equalsIgnoreCase("All") || m.genre().equalsIgnoreCase(g))
                .toList();
    }

    public synchronized Movie requireMovie(int id) {
        Movie movie = movies.get(id);
        if (movie == null) {
            throw new NotFoundException("No movie with id " + id);
        }
        return movie;
    }

    public synchronized List<String> genres() {
        return movies.values().stream().map(Movie::genre).distinct().sorted().toList();
    }

    // ------------------------------------------------------------- showtimes

    public synchronized List<Showtime> showtimesFor(int movieId) {
        return showtimes.values().stream()
                .filter(s -> s.getMovieId() == movieId)
                .sorted(java.util.Comparator.comparing(Showtime::getStartsAt))
                .toList();
    }

    public synchronized Showtime requireShowtime(int id) {
        Showtime showtime = showtimes.get(id);
        if (showtime == null) {
            throw new NotFoundException("No showtime with id " + id);
        }
        return showtime;
    }

    /** Price of one seat: movie base price x showtime multiplier x seat tier. */
    public double priceOf(Movie movie, Showtime showtime, Seat seat) {
        double raw = movie.basePrice() * showtime.getPriceMultiplier() * seat.getTier().priceMultiplier();
        return Math.round(raw * 100.0) / 100.0;
    }

    // -------------------------------------------------------------- bookings

    /**
     * Books the given seats as one transaction. Either every seat is free and
     * all are taken, or nothing changes and this throws.
     */
    public synchronized Booking book(int showtimeId, List<String> requestedSeats,
                                     String customerName, String customerId) {
        Showtime showtime = requireShowtime(showtimeId);
        Movie movie = requireMovie(showtime.getMovieId());

        // Deduplicate but keep the caller's ordering.
        List<String> seatLabels = new ArrayList<>(new LinkedHashSet<>(
                requestedSeats.stream().map(s -> s.trim().toUpperCase(Locale.ROOT)).toList()));

        List<Seat> seats = new ArrayList<>();
        List<String> unknown = new ArrayList<>();
        for (String label : seatLabels) {
            Seat seat = showtime.seat(label);
            if (seat == null) {
                unknown.add(label);
            } else {
                seats.add(seat);
            }
        }
        if (!unknown.isEmpty()) {
            throw new NotFoundException("No such seat in this showtime: " + String.join(", ", unknown));
        }

        // Re-check availability inside the lock. This is the step that makes
        // concurrent requests for the same seat safe.
        List<String> taken = seats.stream().filter(Seat::isBooked).map(Seat::getLabel).toList();
        if (!taken.isEmpty()) {
            throw new SeatUnavailableException(taken);
        }

        double total = 0;
        for (Seat seat : seats) {
            seat.setBooked(true);
            total += priceOf(movie, showtime, seat);
        }

        Booking booking = new Booking(
                UUID.randomUUID().toString(),
                newReference(),
                showtimeId,
                seats.stream().map(Seat::getLabel).toList(),
                customerName.trim(),
                customerId,
                Math.round(total * 100.0) / 100.0,
                LocalDateTime.now());
        bookings.put(booking.id(), booking);
        return booking;
    }

    public synchronized List<Booking> bookingsFor(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            return List.of();
        }
        return bookings.values().stream()
                .filter(b -> customerId.equals(b.customerId()))
                .sorted(java.util.Comparator.comparing(Booking::createdAt).reversed())
                .toList();
    }

    /**
     * Looks up one of this customer's bookings. Someone else's booking is
     * reported as non-existent rather than forbidden, so the endpoint cannot be
     * used to probe for valid booking ids.
     */
    public synchronized Booking requireBooking(String bookingId, String customerId) {
        Booking booking = bookings.get(bookingId);
        if (booking == null || customerId == null || !booking.customerId().equals(customerId)) {
            throw new NotFoundException("No booking with id " + bookingId);
        }
        return booking;
    }

    /** Cancels a booking and releases its seats. */
    public synchronized void cancel(String bookingId, String customerId) {
        Booking booking = requireBooking(bookingId, customerId);
        Showtime showtime = showtimes.get(booking.showtimeId());
        if (showtime != null) {
            for (String label : booking.seatLabels()) {
                Seat seat = showtime.seat(label);
                if (seat != null) {
                    seat.setBooked(false);
                }
            }
        }
        bookings.remove(bookingId);
    }

    private String newReference() {
        StringBuilder sb = new StringBuilder("MB-");
        for (int i = 0; i < 5; i++) {
            sb.append(REFERENCE_ALPHABET.charAt(
                    ThreadLocalRandom.current().nextInt(REFERENCE_ALPHABET.length())));
        }
        return sb.toString();
    }
}
