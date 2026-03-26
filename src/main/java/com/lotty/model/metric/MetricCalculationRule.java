package com.lotty.model.metric;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type" // По этому полю Jackson поймет, какой это класс
        )
@JsonSubTypes({
    @JsonSubTypes.Type(value = CountRule.class, name = "COUNT"),
    @JsonSubTypes.Type(value = SumRule.class, name = "SUM"),
    @JsonSubTypes.Type(value = MeanRule.class, name = "MEAN"),
    @JsonSubTypes.Type(value = RatioRule.class, name = "RATIO"),
    @JsonSubTypes.Type(value = PercentileRule.class, name = "PERCENTILE")
})
public sealed interface MetricCalculationRule
        permits CountRule, SumRule, MeanRule, RatioRule, PercentileRule {}
