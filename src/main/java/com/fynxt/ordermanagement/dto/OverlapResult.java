package com.fynxt.ordermanagement.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OverlapResult {

    private String basket;

    /** Formatted to two decimal places, e.g. "75.00%" */
    private String overlap;
}