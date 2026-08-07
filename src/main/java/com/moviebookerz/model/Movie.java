package com.moviebookerz.model;

/**
 * A film on the schedule, with the credits the printed ticket and the detail
 * page put on screen.
 *
 * <p>{@code posterKey} names a CSS treatment in the frontend rather than a
 * remote image URL, so the site renders with no external network access.
 */
public record Movie(
        int id,
        String title,
        String genre,
        String genreLine,
        int durationMins,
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
        int stars
) {

    /** "2h 28m", as shown next to the year on the detail page. */
    public String runtime() {
        return (durationMins / 60) + "h " + (durationMins % 60) + "m";
    }
}
