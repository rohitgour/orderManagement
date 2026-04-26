package com.fynxt.ordermanagement.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class OverlapResponse {
    private List<OverlapResult> overlaps;
    private String dominantBasket;
    private String riskFlag;
}
