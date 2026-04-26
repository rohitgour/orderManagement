package com.fynxt.ordermanagement.util;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.assertj.core.api.Assertions.*;

class OverlapCalculatorTest {

    @Test
    void workedExample_techHeavy_returns75() {
        Set<String> portfolio = Set.of("AAPL", "TSLA", "NVDA");
        Set<String> basket    = Set.of("AAPL", "MSFT", "GOOGL", "TSLA", "NVDA");
        assertThat(OverlapCalculator.calculateOverlap(portfolio, basket)).isCloseTo(75.0, within(0.01));
    }

    @Test
    void noCommonStocks_returnsZero() {
        Set<String> portfolio = Set.of("AAPL", "TSLA");
        Set<String> basket    = Set.of("JPM", "GS", "BAC");
        assertThat(OverlapCalculator.calculateOverlap(portfolio, basket)).isEqualTo(0.0);
    }

    @Test
    void perfectOverlap_sameSet_returns100() {
        Set<String> stocks = Set.of("AAPL", "MSFT");
        assertThat(OverlapCalculator.calculateOverlap(stocks, stocks)).isCloseTo(100.0, within(0.01));
    }

    @Test
    void emptyPortfolio_returnsZero() {
        assertThat(OverlapCalculator.calculateOverlap(Set.of(), Set.of("AAPL"))).isEqualTo(0.0);
    }

    @Test
    void workedExample_balanced_returns50() {
        Set<String> portfolio = Set.of("AAPL", "TSLA", "NVDA");
        Set<String> basket    = Set.of("AAPL", "JPM", "XOM", "JNJ", "TSLA");
        assertThat(OverlapCalculator.calculateOverlap(portfolio, basket)).isCloseTo(50.0, within(0.01));
    }
}
