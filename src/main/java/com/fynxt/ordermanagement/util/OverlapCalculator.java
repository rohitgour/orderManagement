package com.fynxt.ordermanagement.util;

import java.util.HashSet;
import java.util.Set;

public class OverlapCalculator {

    private OverlapCalculator() {
        // Utility class — not instantiable
    }

    /**
     * Dice-coefficient overlap between a trader's portfolio and a benchmark basket.
     *
     * Formula: [ 2 × |common| / (|portfolio| + |basket|) ] × 100
     *
     * Returns 0.0 if either set is empty (guards against division-by-zero).
     */
    public static double calculateOverlap(Set<String> portfolio, Set<String> basket) {
        int denominator = portfolio.size() + basket.size();
        if (denominator == 0) return 0.0;

        Set<String> common = new HashSet<>(portfolio);
        common.retainAll(basket);

        return (2.0 * common.size() / denominator) * 100;
    }
}
