package com.lotty.controller;

import com.lotty.dto.EventBatchResponse;
import com.lotty.dto.EventRequest;
import com.lotty.service.EventService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
@Slf4j
public class EventController {
    private final EventService eventService;
    private final Counter eventsReceivedCounter;
    private final Counter eventsRejectedCounter;

    public EventController(EventService eventService, MeterRegistry meterRegistry) {
        this.eventService = eventService;
        this.eventsReceivedCounter = meterRegistry.counter("events.received");
        this.eventsRejectedCounter = meterRegistry.counter("events.rejected");
    }

    @PostMapping
    public ResponseEntity<EventBatchResponse> trackBatch(
            @RequestBody List<@Valid EventRequest> requests) {
        log.info("Получен батч событий, размер: {}", requests.size());
        eventsReceivedCounter.increment(requests.size());
        EventBatchResponse response = eventService.processBatch(requests);
        if (response.getRejected() > 0) {
            eventsRejectedCounter.increment(response.getRejected());
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping(value = "/single")
    public ResponseEntity<EventBatchResponse> trackSingle(
            @Valid @RequestBody EventRequest request) {
        log.debug("Получено одиночное событие: {}", request.getEventId());
        eventsReceivedCounter.increment();
        EventBatchResponse response = eventService.processBatch(Collections.singletonList(request));
        if (response.getRejected() > 0) {
            eventsRejectedCounter.increment(response.getRejected());
        }
        return ResponseEntity.ok(response);
    }
}
