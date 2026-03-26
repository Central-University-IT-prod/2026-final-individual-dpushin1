package com.lotty.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ExperimentReportResponse {
    private UUID experimentId;

    private String targetMetricKey;

    private Instant from;
    private Instant to;

    private Map<String, Map<String, Double>> metrics;
}
