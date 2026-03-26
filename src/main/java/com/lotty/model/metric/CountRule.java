package com.lotty.model.metric;

import java.util.Map;

public record CountRule(
        String targetEvent,
        Map<String, String> filters // Опциональные фильтры (например: {"platform": "ios"})
        ) implements MetricCalculationRule {}
