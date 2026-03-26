package com.lotty.controller;

import com.lotty.dto.MetricCreateRequest;
import com.lotty.dto.MetricResponse;
import com.lotty.service.MetricManagementService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/metrics")
@RequiredArgsConstructor
public class MetricController {
    private final MetricManagementService service;

    @PostMapping
    public ResponseEntity<MetricResponse> create(@Valid @RequestBody MetricCreateRequest request) {
        return ResponseEntity.ok(service.createMetric(request));
    }

    @GetMapping
    public ResponseEntity<List<MetricResponse>> getAll() {
        return ResponseEntity.ok(service.getAllMetrics());
    }

    @GetMapping("/{key}")
    public ResponseEntity<MetricResponse> get(@PathVariable String key) {
        return ResponseEntity.ok(service.getMetric(key));
    }
}
