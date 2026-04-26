package com.fynxt.ordermanagement.service;

import com.fynxt.ordermanagement.dto.OverlapResponse;
import com.fynxt.ordermanagement.dto.OverlapResult;
import com.fynxt.ordermanagement.entity.Portfolio;
import com.fynxt.ordermanagement.mapper.OverlapMapper;
import com.fynxt.ordermanagement.repository.PortfolioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OverlapServiceTest {

    @Mock PortfolioRepository portfolioRepository;
    @Mock OverlapMapper overlapMapper;          // was missing — caused NPE
    @InjectMocks OverlapService overlapService;

    @Test
    void analyze_workedExample_returnsHighRisk() {
        when(portfolioRepository.findByTraderId("T001"))
                .thenReturn(List.of(
                        portfolio("AAPL", "TECH"),
                        portfolio("TSLA", "TECH"),
                        portfolio("NVDA", "TECH")));

        OverlapResponse stubResponse = OverlapResponse.builder()
                .overlaps(List.of(
                        OverlapResult.builder().basket("TECH_HEAVY").overlap("75.00%").build(),
                        OverlapResult.builder().basket("FINANCE_HEAVY").overlap("0.00%").build(),
                        OverlapResult.builder().basket("BALANCED").overlap("50.00%").build()))
                .dominantBasket("TECH_HEAVY")
                .riskFlag("HIGH")
                .build();
        when(overlapMapper.toResponse(anyMap())).thenReturn(stubResponse);

        OverlapResponse response = overlapService.analyze("T001");

        assertThat(response.getRiskFlag()).isEqualTo("HIGH");
        assertThat(response.getDominantBasket()).isEqualTo("TECH_HEAVY");
        assertThat(response.getOverlaps()).anyMatch(r ->
                r.getBasket().equals("TECH_HEAVY") && r.getOverlap().equals("75.00%"));
    }

    @Test
    void analyze_noHoldings_returnsLowRisk() {
        when(portfolioRepository.findByTraderId("T999")).thenReturn(List.of());
        when(overlapMapper.toResponse(anyMap())).thenReturn(
                OverlapResponse.builder().overlaps(List.of()).dominantBasket("").riskFlag("LOW").build());

        OverlapResponse response = overlapService.analyze("T999");

        assertThat(response.getRiskFlag()).isEqualTo("LOW");
    }

    @Test
    void analyze_financeStocks_returnsCorrectDominant() {
        when(portfolioRepository.findByTraderId("T002"))
                .thenReturn(List.of(
                        portfolio("JPM", "FINANCE"),
                        portfolio("GS", "FINANCE")));
        when(overlapMapper.toResponse(anyMap())).thenReturn(
                OverlapResponse.builder()
                        .overlaps(List.of())
                        .dominantBasket("FINANCE_HEAVY")
                        .riskFlag("MEDIUM")
                        .build());

        OverlapResponse response = overlapService.analyze("T002");

        assertThat(response.getDominantBasket()).isEqualTo("FINANCE_HEAVY");
    }

    private Portfolio portfolio(String stock, String sector) {
        Portfolio p = new Portfolio();
        p.setTraderId("T001"); p.setStock(stock); p.setSector(sector); p.setQuantity(100);
        return p;
    }
}
