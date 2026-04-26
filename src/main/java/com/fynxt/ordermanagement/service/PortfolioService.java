package com.fynxt.ordermanagement.service;

import com.fynxt.ordermanagement.dto.AddPortfolioRequest;
import com.fynxt.ordermanagement.dto.PortfolioResponse;
import com.fynxt.ordermanagement.entity.Portfolio;
import com.fynxt.ordermanagement.exception.ResourceNotFoundException;
import com.fynxt.ordermanagement.mapper.PortfolioMapper;
import com.fynxt.ordermanagement.repository.PortfolioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PortfolioService {

    private final PortfolioRepository portfolioRepository;
    private final PortfolioMapper portfolioMapper;

    @Transactional(readOnly = true)
    public PortfolioResponse getPortfolio(String traderId) {
        List<Portfolio> holdings = portfolioRepository.findByTraderId(traderId);
        if (holdings.isEmpty()) {
            throw new ResourceNotFoundException("No portfolio found for trader: " + traderId);
        }
        return portfolioMapper.toResponse(traderId, holdings);
    }

    /**
     * Adds shares to a trader's portfolio.
     * If the stock already exists, increments the quantity.
     * If not, creates a new position.
     *
     * Note: save() is called explicitly in both branches — we do not rely on
     * JPA dirty-checking, which would be implicit and fragile in non-transactional
     * or detached-entity scenarios.
     */
    @Transactional
    public void addToPortfolio(String traderId, AddPortfolioRequest request) {
        log.info("Adding to portfolio: trader={} stock={} qty={}",
                traderId, request.getStock(), request.getQuantity());

        Optional<Portfolio> existing = portfolioRepository
                .findByTraderIdAndStock(traderId, request.getStock());

        if (existing.isPresent()) {
            Portfolio portfolio = existing.get();
            portfolio.setQuantity(portfolio.getQuantity() + request.getQuantity());
            portfolioRepository.save(portfolio);   // explicit — no reliance on dirty-checking
        } else {
            Portfolio fresh = new Portfolio();
            fresh.setTraderId(traderId);
            fresh.setStock(request.getStock());
            fresh.setSector(request.getSector());
            fresh.setQuantity(request.getQuantity());
            portfolioRepository.save(fresh);
        }
    }
}
