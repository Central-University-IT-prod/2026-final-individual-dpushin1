package com.lotty.model.metric;

import java.util.Map;

public record RatioRule(
        String numeratorEvent, // Числитель (целевое действие, например "purchase")
        String denominatorEvent, // Знаменатель (базовое действие, например "exposure")
        Map<String, String> numeratorFilters,
        Map<String, String> denominatorFilters)
        implements MetricCalculationRule {}
