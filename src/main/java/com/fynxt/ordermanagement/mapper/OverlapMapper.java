package com.fynxt.ordermanagement.mapper;

import com.fynxt.ordermanagement.dto.OverlapResponse;
import com.fynxt.ordermanagement.dto.OverlapResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Builds an OverlapResponse DTO from pre-calculated overlap scores.
 * Keeps formatting and risk-flag logic out of OverlapService.
 */
@Component
public class OverlapMapper {

    public OverlapResponse toResponse(Map<String, Double> overlapScores) {
        double maxOverlap = 0;
        String dominantBasket = "";

        List<OverlapResult> results = overlapScores.entrySet().stream()
                .map(e -> OverlapResult.builder()
                        .basket(e.getKey())
                        .overlap(String.format("%.2f%%", e.getValue()))
                        .build())
                .toList();

        for (var entry : overlapScores.entrySet()) {
            if (entry.getValue() > maxOverlap) {
                maxOverlap = entry.getValue();
                dominantBasket = entry.getKey();
            }
        }

        return OverlapResponse.builder()
                .overlaps(results)
                .dominantBasket(dominantBasket)
                .riskFlag(toRiskFlag(maxOverlap))
                .build();
    }

    private String toRiskFlag(double overlap) {
        if (overlap >= 60) return "HIGH";
        if (overlap >= 40) return "MEDIUM";
        return "LOW";
    }
}
