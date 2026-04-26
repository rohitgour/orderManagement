package com.fynxt.ordermanagement.controller;

import com.fynxt.ordermanagement.dto.AddPortfolioRequest;
import com.fynxt.ordermanagement.dto.PortfolioResponse;
import com.fynxt.ordermanagement.service.PortfolioService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/api/portfolio")
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @GetMapping("/{traderId}")
    public PortfolioResponse getPortfolio(@PathVariable String traderId) {
        return portfolioService.getPortfolio(traderId);
    }

    @PostMapping("/{traderId}")
    public ResponseEntity<String> addToPortfolio(
            @PathVariable String traderId,
            @RequestBody @Valid AddPortfolioRequest request) {

        portfolioService.addToPortfolio(traderId, request);
        return ResponseEntity.ok("Portfolio updated successfully");
    }
    
}
