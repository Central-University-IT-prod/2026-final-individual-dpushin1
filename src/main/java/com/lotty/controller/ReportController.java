package com.lotty.controller;

import com.lotty.dto.ExperimentReportResponse;
import com.lotty.service.MetricService;
import com.lotty.service.ReportService;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {
    private final MetricService metricService;
    private final ReportService reportService;

    @GetMapping("/experiment/{experimentId}")
    public ResponseEntity<ExperimentReportResponse> getReport(
            @PathVariable UUID experimentId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        ExperimentReportResponse response =
                reportService.generateExperimentReport(experimentId, from, to);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/experiment/{experimentId}/metric/{metricKey}")
    public ResponseEntity<Map<String, Double>> getReport(
            @PathVariable UUID experimentId,
            @PathVariable String metricKey,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return ResponseEntity.ok(metricService.calculateMetric(metricKey, experimentId, from, to));
    }
}
