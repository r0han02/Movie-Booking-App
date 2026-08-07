package com.moviebookerz.web;

import com.moviebookerz.model.Booking;
import com.moviebookerz.model.Movie;
import com.moviebookerz.model.Seat;
import com.moviebookerz.model.SeatTier;
import com.moviebookerz.model.Showtime;
import com.moviebookerz.service.MovieStore;
import com.moviebookerz.web.dto.Views;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Turns domain objects into the JSON shapes the frontend consumes. */
@Component
public class ViewMapper {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH);

    private final MovieStore store;

    public ViewMapper(MovieStore store) {
        this.store = store;
    }

    public Views.MovieSummary movieSummary(Movie movie) {
        List<Showtime> showtimes = store.showtimesFor(movie.id());
        int available = showtimes.stream().mapToInt(Showtime::availableSeatCount).sum();
        return new Views.MovieSummary(
                movie.id(), movie.title(), movie.genre(), movie.genreLine(),
                movie.durationMins(), movie.runtime(), movie.rating(), movie.synopsis(),
                movie.basePrice(), movie.posterKey(), movie.posterEmoji(),
                movie.year(), movie.releaseDate(), movie.director(), movie.writers(),
                movie.music(), movie.starring(), movie.languages(), movie.stars(),
                showtimes.size(), available);
    }

    public Views.ShowtimeSummary showtimeSummary(Movie movie, Showtime showtime) {
        double fromPrice = Math.round(
                movie.basePrice() * showtime.getPriceMultiplier()
                        * SeatTier.REGULAR.priceMultiplier() * 100.0) / 100.0;
        return new Views.ShowtimeSummary(
                showtime.getId(),
                showtime.getMovieId(),
                showtime.getTheatre(),
                showtime.getScreen(),
                showtime.getFormat(),
                showtime.getStartsAt().toString(),
                dayLabel(showtime.getStartsAt().toLocalDate()),
                showtime.getStartsAt().format(DATE),
                showtime.getStartsAt().format(TIME),
                showtime.getEndsAt(movie.durationMins()).format(TIME),
                showtime.availableSeatCount(),
                showtime.totalSeatCount(),
                fromPrice);
    }

    public Views.SeatMap seatMap(Movie movie, Showtime showtime) {
        Map<String, List<Views.SeatView>> byRow = new LinkedHashMap<>();
        Map<String, String> tierByRow = new LinkedHashMap<>();
        for (Seat seat : showtime.allSeats()) {
            String row = String.valueOf(seat.getRow());
            tierByRow.putIfAbsent(row, seat.getTier().name());
            byRow.computeIfAbsent(row, key -> new ArrayList<>()).add(new Views.SeatView(
                    seat.getLabel(),
                    row,
                    seat.getNumber(),
                    seat.getTier().name(),
                    seat.getTier().label(),
                    seat.isBooked(),
                    seat.getNumber() > Showtime.MAIN_BLOCK_SEATS,
                    store.priceOf(movie, showtime, seat)));
        }
        List<Views.SeatRow> rows = byRow.entrySet().stream()
                .map(e -> new Views.SeatRow(e.getKey(), tierByRow.get(e.getKey()), e.getValue()))
                .toList();

        // Legend, cheapest first, priced for this particular screening.
        List<Views.TierView> tiers = Arrays.stream(SeatTier.values())
                .map(t -> new Views.TierView(t.name(), t.label(),
                        Math.round(movie.basePrice() * showtime.getPriceMultiplier()
                                * t.priceMultiplier() * 100.0) / 100.0))
                .toList();

        return new Views.SeatMap(showtimeSummary(movie, showtime), movieSummary(movie), rows, tiers);
    }

    public Views.BookingView bookingView(Booking booking) {
        Showtime showtime = store.requireShowtime(booking.showtimeId());
        Movie movie = store.requireMovie(showtime.getMovieId());
        return new Views.BookingView(
                booking.id(),
                booking.reference(),
                booking.showtimeId(),
                movieSummary(movie),
                showtime.getTheatre(),
                showtime.getScreen(),
                showtime.getFormat(),
                showtime.getStartsAt().toString(),
                dayLabel(showtime.getStartsAt().toLocalDate()),
                showtime.getStartsAt().format(DATE),
                showtime.getStartsAt().format(TIME),
                showtime.getEndsAt(movie.durationMins()).format(TIME),
                booking.seatLabels(),
                booking.customerName(),
                booking.total(),
                booking.createdAt().format(STAMP),
                "/api/bookings/" + booking.id() + "/qr.png");
    }

    private String dayLabel(LocalDate date) {
        LocalDate today = LocalDate.now();
        if (date.equals(today)) {
            return "Today";
        }
        if (date.equals(today.plusDays(1))) {
            return "Tomorrow";
        }
        return date.format(DAY);
    }
}
