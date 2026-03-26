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
public class CreateExperimentRequest {
    @NotBlank(message = "Название эксперимента обязательно")
    private String name;

    @NotBlank(message = "Ключ флага обязателен")
    private String flagKey;

    @Min(value = 0, message = "Аудитория не может быть меньше 0%")
    @Max(value = 100, message = "Аудитория не может быть больше 100%")
    private Integer audiencePercent;

    private String targetingRule;

    @Min(value = 1, message = "Минимум 1 апрув")
    private Integer minApprovals;

    private String conflictDomain;

    @Min(0)
    @Max(100)
    private Integer priority;

    @NotEmpty(message = "Список вариантов не может быть пустым")
    @Valid
    private List<VariantRequest> variants;

    @Valid private List<GuardrailRequest> guardrails;

    @NotBlank(message = "Целевая метрика обязательна")
    private String targetMetricKey;
}
