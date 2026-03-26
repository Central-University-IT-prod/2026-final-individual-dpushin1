package com.lotty.model.metric;

import java.util.Map;

public record PercentileRule(
        String targetEvent,
        String valuePath,
        double percentile, // Например, 0.95
        Map<String, String> filters)
        implements MetricCalculationRule {}
