package com.lotty.controller;

import com.lotty.dto.BatchDecideResponse;
import com.lotty.dto.DecideRequest;
import com.lotty.service.DecideService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Slf4j
public class DecideController {

    private final DecideService decideService;
    private final Counter decideRequestsCounter;
    private final Counter decideErrorsCounter;

    public DecideController(DecideService decideService, MeterRegistry meterRegistry) {
        this.decideService = decideService;
        this.decideRequestsCounter = meterRegistry.counter("decide.requests");
        this.decideErrorsCounter = meterRegistry.counter("decide.errors");
    }

    @PostMapping("/decide")
    public ResponseEntity<BatchDecideResponse> decide(@Valid @RequestBody DecideRequest request) {
        decideRequestsCounter.increment();
        try {
            return ResponseEntity.ok(decideService.decideBatch(request));
        } catch (Exception e) {
            decideErrorsCounter.increment();
            log.error(
                    "Ошибка при принятии решения для entityId={}: {}",
                    request.getEntityId(),
                    e.getMessage(),
                    e);
            throw e;
        }
    }
}
