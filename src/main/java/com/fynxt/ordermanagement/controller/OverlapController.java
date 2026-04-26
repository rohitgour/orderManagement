package com.fynxt.ordermanagement.controller;

import com.fynxt.ordermanagement.dto.OverlapResponse;
import com.fynxt.ordermanagement.service.OverlapService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/api/overlap")
@RequiredArgsConstructor
public class OverlapController {

    private final OverlapService overlapService;

    @GetMapping("/{traderId}")
    public OverlapResponse getOverlap(@PathVariable String traderId) {
        return overlapService.analyze(traderId);
    }
}