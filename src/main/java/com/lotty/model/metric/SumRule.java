package com.lotty.model.metric;

import java.util.Map;

public record SumRule(
        String targetEvent,
        String valuePath, // Откуда брать значение (например "amount")
        Map<String, String> filters)
        implements MetricCalculationRule {}
