package com.lotty.model.metric;

import java.util.Map;

public record MeanRule(String targetEvent, String valuePath, Map<String, String> filters)
        implements MetricCalculationRule {}
