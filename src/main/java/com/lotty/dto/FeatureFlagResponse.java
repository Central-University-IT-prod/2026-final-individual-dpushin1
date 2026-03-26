package com.lotty.dto;

import com.lotty.entity.FeatureFlag;
import com.lotty.model.FeatureType;
import java.time.Instant;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FeatureFlagResponse {
    private String key;
    private Object defaultValue;
    private FeatureType type;
    private String description;
    private Instant createdAt;
    private Instant updatedAt;

    public static FeatureFlagResponse fromEntity(FeatureFlag featureFlag) {
        return FeatureFlagResponse.builder()
                .key(featureFlag.getKey())
                .defaultValue(featureFlag.getDefaultValue())
                .type(featureFlag.getType())
                .description(featureFlag.getDescription())
                .createdAt(featureFlag.getCreatedAt())
                .updatedAt(featureFlag.getUpdatedAt())
                .build();
    }

    private static Object castValue(String value, FeatureType type) {
        if (value == null) return null;
        try {
            return switch (type) {
                case BOOLEAN -> Boolean.parseBoolean(value);
                case NUMBER -> {
                    if (value.contains(".")) yield Double.parseDouble(value);
                    yield Long.parseLong(value);
                }
                default -> value;
            };
        } catch (Exception e) {
            return value;
        }
    }
}
