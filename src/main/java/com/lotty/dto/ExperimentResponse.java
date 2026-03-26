package com.lotty.dto;

import com.lotty.entity.Experiment;
import com.lotty.model.ExperimentStatus;
import com.lotty.model.FinishOutcome;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ExperimentResponse {
    private String name;
    private UUID id;
    private String flagKey;
    private ExperimentStatus status;
    private Integer audiencePercent;
    private String targetingDslRule;
    private Integer minApprovals;
    private String conflictDomain;
    private Integer priority;
    private String targetMetricKey;

    // Результаты завершения
    private FinishOutcome finishOutcome;
    private String finishComment;

    private UUID createdBy;
    private Instant createdAt;
    private Instant updatedAt;

    private List<VariantResponse> variants;
    private List<ExperimentApprovalDto> approvals;
    private List<GuardrailResponse> guardrails;
    private Long version;

    public static ExperimentResponse fromEntity(Experiment entity) {
        return ExperimentResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .flagKey(entity.getFlagKey())
                .status(entity.getStatus())
                .audiencePercent(entity.getAudiencePercent())
                .targetingDslRule(entity.getTargetingDslRule())
                .minApprovals(entity.getMinApprovals())
                .conflictDomain(entity.getConflictDomain())
                .targetMetricKey(entity.getTargetMetricKey())
                .priority(entity.getPriority() != null ? entity.getPriority() : 0)
                .finishOutcome(entity.getFinishOutcome())
                .finishComment(entity.getFinishComment())
                .createdBy(entity.getCreatedBy())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .version(entity.getVersion())
                .variants(
                        entity.getVariants().stream()
                                .map(VariantResponse::fromEntity)
                                .collect(Collectors.toList()))
                .guardrails(
                        entity.getGuardrails() != null
                                ? entity.getGuardrails().stream()
                                        .map(GuardrailResponse::fromEntity)
                                        .toList()
                                : Collections.emptyList())
                .approvals(
                        entity.getApprovals() != null
                                ? entity.getApprovals().stream()
                                        .map(ExperimentApprovalDto::fromEntity)
                                        .toList()
                                : Collections.emptyList())
                .build();
    }
}
