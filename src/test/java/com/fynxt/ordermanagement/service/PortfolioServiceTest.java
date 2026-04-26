package com.fynxt.ordermanagement.service;

import com.fynxt.ordermanagement.dto.AddPortfolioRequest;
import com.fynxt.ordermanagement.dto.PortfolioResponse;
import com.fynxt.ordermanagement.entity.Portfolio;
import com.fynxt.ordermanagement.exception.ResourceNotFoundException;
import com.fynxt.ordermanagement.mapper.PortfolioMapper;
import com.fynxt.ordermanagement.repository.PortfolioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PortfolioServiceTest {

    @Mock PortfolioRepository portfolioRepository;
    @Mock PortfolioMapper     portfolioMapper;
    @InjectMocks PortfolioService portfolioService;

    // ── getPortfolio ──────────────────────────────────────────────────────────

    @Test
    void getPortfolio_returnsResponse_whenHoldingsExist() {
        List<Portfolio> holdings = List.of(buildPortfolio("AAPL", "TECH", 100));
        when(portfolioRepository.findByTraderId("T001")).thenReturn(holdings);

        PortfolioResponse expected = PortfolioResponse.builder()
                .traderId("T001")
                .positions(Map.of("AAPL", 100))
                .sectorBreakdown(Map.of("TECH", 100))
                .build();
        when(portfolioMapper.toResponse("T001", holdings)).thenReturn(expected);

        PortfolioResponse result = portfolioService.getPortfolio("T001");

        assertThat(result.getTraderId()).isEqualTo("T001");
        assertThat(result.getPositions()).containsEntry("AAPL", 100);
    }

    @Test
    void getPortfolio_throwsNotFound_whenNoHoldings() {
        when(portfolioRepository.findByTraderId("T999")).thenReturn(List.of());

        assertThatThrownBy(() -> portfolioService.getPortfolio("T999"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("T999");
    }

    // ── addToPortfolio ────────────────────────────────────────────────────────

    @Test
    void addToPortfolio_incrementsQuantity_whenStockAlreadyExists() {
        Portfolio existing = buildPortfolio("AAPL", "TECH", 100);
        when(portfolioRepository.findByTraderIdAndStock("T001", "AAPL"))
                .thenReturn(Optional.of(existing));

        AddPortfolioRequest request = new AddPortfolioRequest();
        request.setStock("AAPL"); request.setSector("TECH"); request.setQuantity(50);

        portfolioService.addToPortfolio("T001", request);

        assertThat(existing.getQuantity()).isEqualTo(150);
        verify(portfolioRepository).save(existing);
    }

    @Test
    void addToPortfolio_createsNewPosition_whenStockNotOwned() {
        when(portfolioRepository.findByTraderIdAndStock("T001", "NVDA"))
                .thenReturn(Optional.empty());
        when(portfolioRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AddPortfolioRequest request = new AddPortfolioRequest();
        request.setStock("NVDA"); request.setSector("TECH"); request.setQuantity(75);

        portfolioService.addToPortfolio("T001", request);

        verify(portfolioRepository).save(argThat(p ->
                p.getStock().equals("NVDA") && p.getQuantity() == 75));
    }

    private Portfolio buildPortfolio(String stock, String sector, int qty) {
        Portfolio p = new Portfolio();
        p.setTraderId("T001"); p.setStock(stock); p.setSector(sector); p.setQuantity(qty);
        return p;
    }
}
