package com.lotty.dto;

import com.lotty.entity.Guardrail;
import com.lotty.model.GuardrailAction;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GuardrailResponse {
    private UUID id;
    private String metricKey;
    private Double threshold;
    private Integer timeWindowMinutes;
    private GuardrailAction action;

    public static GuardrailResponse fromEntity(Guardrail entity) {
        return GuardrailResponse.builder()
                .id(entity.getId())
                .metricKey(entity.getMetricKey())
                .threshold(entity.getThreshold())
                .timeWindowMinutes(entity.getTimeWindowMinutes())
                .action(entity.getAction())
                .build();
    }
}
