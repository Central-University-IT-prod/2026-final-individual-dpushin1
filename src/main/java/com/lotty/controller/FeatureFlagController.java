package com.lotty.controller;

import com.lotty.dto.CreateFeatureFlagRequest;
import com.lotty.dto.FeatureFlagResponse;
import com.lotty.dto.UpdateFeatureFlagRequest;
import com.lotty.service.FeatureFlagService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/feature-flags")
@RequiredArgsConstructor
@Slf4j
// РОЛИ - АДМИН И ЭКСПЕРИМЕНТЕР
public class FeatureFlagController {
    private final FeatureFlagService featureFlagService;

    @PostMapping
    public ResponseEntity<FeatureFlagResponse> createFlag(
            @Valid @RequestBody CreateFeatureFlagRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(featureFlagService.createFeatureFlag(request));
    }

    @GetMapping
    public ResponseEntity<List<FeatureFlagResponse>> getAllFlags() {
        return ResponseEntity.ok(featureFlagService.getAllFlags());
    }

    @GetMapping("/{key}")
    public ResponseEntity<FeatureFlagResponse> getFlag(@PathVariable String key) {
        return ResponseEntity.ok(featureFlagService.getFlag(key));
    }

    @PatchMapping("/{key}/default-value")
    public ResponseEntity<FeatureFlagResponse> updateDefaultValue(
            @PathVariable String key, @Valid @RequestBody UpdateFeatureFlagRequest request) {
        return ResponseEntity.ok(featureFlagService.updateFeatureFlag(key, request));
    }
}
