package com.moviebookerz.web.dto;

import java.util.List;

/** Response shapes returned by the REST API. */
public final class Views {

    private Views() {
    }

    public record MovieSummary(
            int id,
            String title,
            String genre,
            String genreLine,
            int durationMins,
            String runtime,
            String rating,
            String synopsis,
            double basePrice,
            String posterKey,
            String posterEmoji,
            int year,
            String releaseDate,
            String director,
            String writers,
            String music,
            String starring,
            String languages,
            int stars,
            int showtimeCount,
            int seatsAvailable
    ) {
    }

    public record MovieDetail(
            MovieSummary movie,
            List<ShowtimeSummary> showtimes
    ) {
    }

    public record ShowtimeSummary(
            int id,
            int movieId,
            String theatre,
            String screen,
            String format,
            String startsAt,
            String dayLabel,
            String dateLabel,
            String timeLabel,
            String endTimeLabel,
            int seatsAvailable,
            int seatsTotal,
            double fromPrice
    ) {
    }

    /** One entry in the seat-map legend. */
    public record TierView(
            String name,
            String label,
            double price
    ) {
    }

    public record SeatView(
            String label,
            String row,
            int number,
            String tier,
            String tierLabel,
            boolean booked,
            boolean sideBlock,
            double price
    ) {
    }

    public record SeatRow(
            String row,
            String tier,
            List<SeatView> seats
    ) {
    }

    public record SeatMap(
            ShowtimeSummary showtime,
            MovieSummary movie,
            List<SeatRow> rows,
            List<TierView> tiers
    ) {
    }

    public record BookingView(
            String id,
            String reference,
            int showtimeId,
            MovieSummary movie,
            String theatre,
            String screen,
            String format,
            String startsAt,
            String dayLabel,
            String dateLabel,
            String timeLabel,
            String endTimeLabel,
            List<String> seatLabels,
            String customerName,
            double total,
            String createdAt,
            String qrUrl
    ) {
    }

    public record ApiError(
            int status,
            String error,
            String message,
            List<String> seats
    ) {
    }
}
