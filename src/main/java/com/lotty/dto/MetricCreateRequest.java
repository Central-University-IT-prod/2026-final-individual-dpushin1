package com.lotty.dto;

import com.lotty.model.metric.MetricCalculationRule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MetricCreateRequest {
    @NotBlank(message = "Ключ метрики обязателен")
    private String key;

    @NotBlank(message = "Название метрики обязательно")
    private String name;

    private String description;

    @NotNull(message = "Правило расчета обязательно")
    private MetricCalculationRule calculationRule;
}
