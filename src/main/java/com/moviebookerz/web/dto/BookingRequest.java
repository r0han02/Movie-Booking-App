package com.moviebookerz.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of {@code POST /api/bookings}. */
public record BookingRequest(

        @Positive(message = "A showtime must be selected")
        int showtimeId,

        @NotEmpty(message = "Select at least one seat")
        @Size(max = 10, message = "You can book at most 10 seats at a time")
        List<String> seatLabels,

        @NotBlank(message = "Your name is required")
        @Size(max = 60, message = "Name must be 60 characters or fewer")
        String customerName
) {
}
