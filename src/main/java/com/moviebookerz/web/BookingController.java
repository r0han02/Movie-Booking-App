package com.moviebookerz.web;

import com.moviebookerz.model.Booking;
import com.moviebookerz.service.MovieStore;
import com.moviebookerz.web.dto.BookingRequest;
import com.moviebookerz.web.dto.Views;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Bookings are scoped to the browser-generated UUID in {@code X-Customer-Id}.
 * There is no login: that header is the whole identity model, which is enough
 * for "My Bookings" to survive page reloads.
 */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final MovieStore store;
    private final ViewMapper mapper;

    public BookingController(MovieStore store, ViewMapper mapper) {
        this.store = store;
        this.mapper = mapper;
    }

    @PostMapping
    public Views.BookingView create(
            @Valid @RequestBody BookingRequest request,
            @RequestHeader(name = "X-Customer-Id", required = false) String customerId) {
        Booking booking = store.book(
                request.showtimeId(),
                request.seatLabels(),
                request.customerName(),
                requireCustomerId(customerId));
        return mapper.bookingView(booking);
    }

    @GetMapping
    public List<Views.BookingView> mine(
            @RequestHeader(name = "X-Customer-Id", required = false) String customerId) {
        return store.bookingsFor(customerId).stream().map(mapper::bookingView).toList();
    }

    /**
     * The QR printed on the ticket stub. It is a real, scannable code carrying
     * the booking reference, screening and seats.
     */
    @GetMapping(value = "/{id}/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qr(
            @PathVariable("id") String id,
            @RequestHeader(name = "X-Customer-Id", required = false) String customerId) {
        Booking booking = store.requireBooking(id, requireCustomerId(customerId));
        Views.BookingView view = mapper.bookingView(booking);
        String payload = String.join(" | ",
                booking.reference(),
                view.movie().title(),
                view.theatre() + " " + view.screen(),
                view.dateLabel() + " " + view.timeLabel(),
                "Seats: " + String.join(",", booking.seatLabels()));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache())
                .body(QrCodes.pngFor(payload, 360));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(
            @PathVariable("id") String id,
            @RequestHeader(name = "X-Customer-Id", required = false) String customerId) {
        store.cancel(id, requireCustomerId(customerId));
        return ResponseEntity.noContent().build();
    }

    private String requireCustomerId(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing X-Customer-Id header");
        }
        return customerId;
    }
}
