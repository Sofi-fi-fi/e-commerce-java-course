package com.cosmocats.intergalacticmarket.controller;

import com.cosmocats.intergalacticmarket.dto.PopularProductResponseDto;
import com.cosmocats.intergalacticmarket.mapper.ReportMapper;
import com.cosmocats.intergalacticmarket.service.ReportService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reportService;
    private final ReportMapper reportMapper;

    public ReportController(ReportService reportService, ReportMapper reportMapper) {
        this.reportService = reportService;
        this.reportMapper = reportMapper;
    }

    @GetMapping("/popular-products")
    public ResponseEntity<List<PopularProductResponseDto>> getPopularProducts(
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return ResponseEntity.ok(reportService.getPopularProducts(limit).stream()
                .map(reportMapper::toPopularProductDto)
                .toList());
    }
}
