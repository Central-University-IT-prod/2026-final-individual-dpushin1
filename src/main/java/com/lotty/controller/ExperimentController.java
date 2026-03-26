package com.lotty.controller;

import com.lotty.dto.*;
import com.lotty.service.ExperimentLifecycleService;
import com.lotty.service.ExperimentManagementService;
import com.lotty.service.ExperimentReviewService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/experiments")
@RequiredArgsConstructor
@Slf4j
public class ExperimentController {
    private final ExperimentManagementService managementService;
    private final ExperimentLifecycleService lifecycleService;
    private final ExperimentReviewService reviewService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EXPERIMENTER')")
    public ResponseEntity<ExperimentResponse> createDraft(
            @Valid @RequestBody CreateExperimentRequest request,
            @AuthenticationPrincipal UserDetails currentUser) {
        UUID creatorId = UUID.nameUUIDFromBytes(currentUser.getUsername().getBytes());
        return ResponseEntity.ok(managementService.createDraft(request, creatorId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EXPERIMENTER')")
    public ResponseEntity<ExperimentResponse> updateDraft(
            @PathVariable UUID id, @Valid @RequestBody UpdateExperimentRequest request) {
        ExperimentResponse experimentResponse = managementService.updateDraft(id, request);
        return ResponseEntity.ok(experimentResponse);
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN', 'EXPERIMENTER')")
    public ResponseEntity<ExperimentResponse> submitForReview(@PathVariable UUID id) {
        return ResponseEntity.ok(lifecycleService.submitForReview(id));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'APPROVER')")
    public ResponseEntity<ExperimentResponse> approve(
            @PathVariable UUID id,
            @RequestBody(required = false) ApproveRequest request,
            @AuthenticationPrincipal UserDetails currentUser) {
        UUID approverId = UUID.nameUUIDFromBytes(currentUser.getUsername().getBytes());
        String comment = request != null ? request.getComment() : null;
        ExperimentResponse experimentResponse = reviewService.approve(id, approverId, comment);
        return ResponseEntity.ok(experimentResponse);
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasAnyRole('ADMIN', 'EXPERIMENTER')")
    public ResponseEntity<ExperimentResponse> start(@PathVariable UUID id) {
        return ResponseEntity.ok(lifecycleService.start(id));
    }

    @PostMapping("/{id}/request-changes")
    @PreAuthorize("hasAnyRole('ADMIN', 'APPROVER')")
    public ResponseEntity<ExperimentResponse> requestChanges(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal UserDetails currentUser) {
        UUID approverId = UUID.nameUUIDFromBytes(currentUser.getUsername().getBytes());
        ExperimentResponse experimentResponse =
                reviewService.requestChanges(id, approverId, request.getReason());
        return ResponseEntity.ok(experimentResponse);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'APPROVER')")
    public ResponseEntity<ExperimentResponse> reject(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal UserDetails currentUser) {
        UUID approverId = UUID.nameUUIDFromBytes(currentUser.getUsername().getBytes());
        ExperimentResponse experimentResponse =
                reviewService.reject(id, approverId, request.getReason());
        return ResponseEntity.ok(experimentResponse);
    }

    @PostMapping("/{id}/rework")
    @PreAuthorize("hasAnyRole('ADMIN', 'EXPERIMENTER')")
    public ResponseEntity<ExperimentResponse> rework(@PathVariable UUID id) {
        ExperimentResponse experimentResponse = lifecycleService.rework(id);
        return ResponseEntity.ok(experimentResponse);
    }

    @PostMapping("/{id}/pause")
    @PreAuthorize("hasAnyRole('ADMIN', 'EXPERIMENTER')")
    public ResponseEntity<ExperimentResponse> pause(@PathVariable UUID id) {
        return ResponseEntity.ok(lifecycleService.pause(id));
    }

    @PostMapping("/{id}/finish")
    @PreAuthorize("hasAnyRole('ADMIN', 'EXPERIMENTER')")
    public ResponseEntity<ExperimentResponse> finish(
            @PathVariable UUID id, @RequestBody FinishExperimentRequest finishRequest) {
        return ResponseEntity.ok(lifecycleService.finish(id, finishRequest));
    }
}
