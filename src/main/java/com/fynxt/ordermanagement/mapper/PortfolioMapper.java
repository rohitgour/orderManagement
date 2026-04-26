package com.fynxt.ordermanagement.mapper;

import com.fynxt.ordermanagement.dto.PortfolioResponse;
import com.fynxt.ordermanagement.entity.Portfolio;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Maps a list of Portfolio rows (one per stock) into a PortfolioResponse DTO
 * that groups by stock and rolls up totals by sector.
 */
@Component
public class PortfolioMapper {

    public PortfolioResponse toResponse(String traderId, List<Portfolio> holdings) {
        Map<String, Integer> positions = holdings.stream()
                .collect(Collectors.toMap(Portfolio::getStock, Portfolio::getQuantity));

        Map<String, Integer> sectorBreakdown = holdings.stream()
                .collect(Collectors.groupingBy(
                        Portfolio::getSector,
                        Collectors.summingInt(Portfolio::getQuantity)));

        return PortfolioResponse.builder()
                .traderId(traderId)
                .positions(positions)
                .sectorBreakdown(sectorBreakdown)
                .build();
    }
}
