package com.lotty.dto;

import com.lotty.model.GuardrailAction;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class GuardrailRequest {
    @NotBlank(message = "Метрика для guardrail обязательна")
    private String metricKey;

    @NotNull(message = "Порог срабатывания обязателен")
    private Double threshold;

    @NotNull(message = "Окно наблюдения обязательно")
    @Min(value = 1, message = "Окно наблюдения должно быть не менее 1 минуты")
    private Integer windowMinutes;

    @NotNull(message = "Действие при срабатывании обязательно")
    private GuardrailAction action;
}
