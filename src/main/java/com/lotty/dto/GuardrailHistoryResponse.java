package com.lotty.dto;

import com.lotty.entity.GuardrailHistory;
import com.lotty.model.GuardrailAction;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GuardrailHistoryResponse {
    private UUID id;
    private String metricKey;
    private Double threshold;
    private Double actualValue;
    private Integer timeWindowMinutes;
    private GuardrailAction actionTaken;
    private Instant triggeredAt;

    public static GuardrailHistoryResponse fromEntity(GuardrailHistory entity) {
        return GuardrailHistoryResponse.builder()
                .id(entity.getId())
                .metricKey(entity.getMetricKey())
                .threshold(entity.getThreshold())
                .actualValue(entity.getActualValue())
                .timeWindowMinutes(entity.getTimeWindowMinutes())
                .actionTaken(entity.getActionTaken())
                .triggeredAt(entity.getTriggeredAt())
                .build();
    }
}
