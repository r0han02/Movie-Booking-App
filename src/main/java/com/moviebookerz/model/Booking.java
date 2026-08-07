package com.moviebookerz.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * A confirmed booking. {@code customerId} is the browser-generated UUID sent in
 * the {@code X-Customer-Id} header, which is how "My Bookings" works without
 * any login; {@code reference} is the short human-readable code shown on the
 * confirmation screen.
 */
public record Booking(
        String id,
        String reference,
        int showtimeId,
        List<String> seatLabels,
        String customerName,
        String customerId,
        double total,
        LocalDateTime createdAt
) {
}
