package com.fynxt.ordermanagement.service;

import com.fynxt.ordermanagement.dto.OverlapResponse;
import com.fynxt.ordermanagement.entity.Portfolio;
import com.fynxt.ordermanagement.mapper.OverlapMapper;
import com.fynxt.ordermanagement.repository.PortfolioRepository;
import com.fynxt.ordermanagement.util.BasketConstants;
import com.fynxt.ordermanagement.util.OverlapCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OverlapService {

    private final PortfolioRepository portfolioRepository;
    private final OverlapMapper overlapMapper;

    public OverlapResponse analyze(String traderId) {
        List<Portfolio> holdings = portfolioRepository.findByTraderId(traderId);

        Set<String> portfolioStocks = holdings.stream()
                .map(Portfolio::getStock)
                .collect(Collectors.toSet());

        // Pure Java calculation — no DB calls inside OverlapCalculator
        Map<String, Double> scores = new LinkedHashMap<>();
        for (var entry : BasketConstants.BASKETS.entrySet()) {
            scores.put(entry.getKey(),
                    OverlapCalculator.calculateOverlap(portfolioStocks, entry.getValue()));
        }

        return overlapMapper.toResponse(scores);
    }
}
