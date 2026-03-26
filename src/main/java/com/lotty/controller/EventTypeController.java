package com.lotty.controller;

import com.lotty.dto.EventTypeCreateRequest;
import com.lotty.dto.EventTypeResponse;
import com.lotty.dto.EventTypeUpdateRequest;
import com.lotty.service.EventTypeService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/event-types")
@RequiredArgsConstructor
@Slf4j
public class EventTypeController {
    private final EventTypeService service;

    @PostMapping
    public ResponseEntity<EventTypeResponse> create(
            @Valid @RequestBody EventTypeCreateRequest request) {
        return ResponseEntity.ok(service.create(request));
    }

    @PutMapping("/{key}")
    public ResponseEntity<EventTypeResponse> update(
            @PathVariable String key, @Valid @RequestBody EventTypeUpdateRequest request) {
        return ResponseEntity.ok(service.update(key, request));
    }

    @GetMapping("/{key}")
    public ResponseEntity<EventTypeResponse> get(@PathVariable String key) {
        return ResponseEntity.ok(service.get(key));
    }

    @GetMapping
    public ResponseEntity<List<EventTypeResponse>> getAll() {
        return ResponseEntity.ok(service.getAllEventTypes());
    }
}
