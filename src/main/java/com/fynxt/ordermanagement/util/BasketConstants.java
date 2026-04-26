package com.fynxt.ordermanagement.util;

import java.util.Map;
import java.util.Set;

public class BasketConstants {

    public static final Map<String, Set<String>> BASKETS = Map.of(
            "TECH_HEAVY", Set.of("AAPL", "MSFT", "GOOGL", "TSLA", "NVDA"),
            "FINANCE_HEAVY", Set.of("JPM", "GS", "BAC", "MS", "WFC"),
            "BALANCED", Set.of("AAPL", "JPM", "XOM", "JNJ", "TSLA")
    );
}
