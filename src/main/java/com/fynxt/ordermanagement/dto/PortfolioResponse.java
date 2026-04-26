package com.fynxt.ordermanagement.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class PortfolioResponse {

    private String traderId;

    /** stock → total shares held */
    private Map<String, Integer> positions;

    /** sector → total shares held across all stocks in that sector */
    private Map<String, Integer> sectorBreakdown;
}