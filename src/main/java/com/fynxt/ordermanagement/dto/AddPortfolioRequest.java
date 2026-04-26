package com.fynxt.ordermanagement.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AddPortfolioRequest {

    @NotBlank
    private String stock;

    @NotBlank
    private String sector;

    @Min(1)
    private int quantity;
}