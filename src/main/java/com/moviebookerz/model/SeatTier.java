package com.moviebookerz.model;

/**
 * The four seat classes the auditorium sells, matching the design's colour-coded
 * legend. Ordered cheapest to dearest.
 */
public enum SeatTier {
    REGULAR("Regular", 1.0),
    CLUB("Club", 1.3),
    LOUNGE("Lounge", 1.6),
    VIP("VIP", 2.0);

    private final String label;
    private final double priceMultiplier;

    SeatTier(String label, double priceMultiplier) {
        this.label = label;
        this.priceMultiplier = priceMultiplier;
    }

    public String label() {
        return label;
    }

    public double priceMultiplier() {
        return priceMultiplier;
    }
}
