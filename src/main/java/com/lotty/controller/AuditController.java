package com.lotty.controller;

import com.lotty.dto.GuardrailHistoryResponse;
import com.lotty.dto.ReviewHistoryResponse;
import com.lotty.repository.GuardrailHistoryRepository;
import com.lotty.repository.ReviewHistoryRepository;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/experiments/{id}/audit")
@RequiredArgsConstructor
public class AuditController {

    private final ReviewHistoryRepository reviewRepository;
    private final GuardrailHistoryRepository guardrailRepository;

    @GetMapping("/reviews")
    public ResponseEntity<List<ReviewHistoryResponse>> getReviewHistory(@PathVariable UUID id) {
        List<ReviewHistoryResponse> history =
                reviewRepository.findByExperimentIdOrderByCreatedAtDesc(id).stream()
                        .map(ReviewHistoryResponse::fromEntity)
                        .collect(Collectors.toList());
        return ResponseEntity.ok(history);
    }

    @GetMapping("/guardrails")
    public ResponseEntity<List<GuardrailHistoryResponse>> getGuardrailHistory(
            @PathVariable UUID id) {
        List<GuardrailHistoryResponse> history =
                guardrailRepository.findByExperimentIdOrderByTriggeredAtDesc(id).stream()
                        .map(GuardrailHistoryResponse::fromEntity)
                        .collect(Collectors.toList());
        return ResponseEntity.ok(history);
    }
}
