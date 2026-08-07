package com.moviebookerz.web;

import com.moviebookerz.service.NotFoundException;
import com.moviebookerz.service.SeatUnavailableException;
import com.moviebookerz.web.dto.Views;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

/** Turns the service layer's exceptions into clean JSON the frontend can show. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Views.ApiError> notFound(NotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), List.of());
    }

    @ExceptionHandler(SeatUnavailableException.class)
    public ResponseEntity<Views.ApiError> seatTaken(SeatUnavailableException ex) {
        String seats = String.join(", ", ex.getSeatLabels());
        return build(HttpStatus.CONFLICT,
                "Sorry, " + seats + " " + (ex.getSeatLabels().size() == 1 ? "was" : "were")
                        + " just booked by someone else. Please pick another seat.",
                ex.getSeatLabels());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Views.ApiError> invalid(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getDefaultMessage() == null ? e.getField() + " is invalid" : e.getDefaultMessage())
                .distinct()
                .collect(Collectors.joining(". "));
        return build(HttpStatus.BAD_REQUEST, message.isBlank() ? "Invalid request" : message, List.of());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Views.ApiError> status(ResponseStatusException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        return build(status == null ? HttpStatus.INTERNAL_SERVER_ERROR : status, ex.getReason(), List.of());
    }

    private ResponseEntity<Views.ApiError> build(HttpStatus status, String message, List<String> seats) {
        return ResponseEntity.status(status).body(new Views.ApiError(
                status.value(),
                status.getReasonPhrase(),
                message == null ? status.getReasonPhrase() : message,
                seats));
    }
}
