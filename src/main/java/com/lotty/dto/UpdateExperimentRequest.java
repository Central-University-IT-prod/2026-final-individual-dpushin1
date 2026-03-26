package com.lotty.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateExperimentRequest {
    @NotBlank private String name;

    @Min(0)
    @Max(100)
    private Integer audiencePercent;

    private String targetingRule;
    private Integer minApprovals;
    private String conflictDomain;

    @Min(0)
    @Max(100)
    private Integer priority;

    @NotEmpty @Valid private List<VariantRequest> variants;
    @Valid private List<GuardrailRequest> guardrails;

    @NotBlank(message = "Целевая метрика обязательна")
    private String targetMetricKey;
}
