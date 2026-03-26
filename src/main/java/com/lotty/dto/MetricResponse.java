package com.lotty.dto;

import com.lotty.entity.Metric;
import com.lotty.model.metric.MetricCalculationRule;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MetricResponse {
    private String key;
    private String name;
    private String description;
    private MetricCalculationRule calculationRule;

    public static MetricResponse fromEntity(Metric metric) {
        return MetricResponse.builder()
                .key(metric.getKey())
                .name(metric.getName())
                .description(metric.getDescription())
                .calculationRule(metric.getCalculationRule())
                .build();
    }
}
