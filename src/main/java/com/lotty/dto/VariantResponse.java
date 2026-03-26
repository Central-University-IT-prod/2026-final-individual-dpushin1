package com.lotty.dto;

import com.lotty.entity.Variant;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class VariantResponse {
    private UUID id;
    private String name;
    private Object value;
    private Integer weight;
    private boolean isControl;

    // Для отладки могут пригодиться
    private Integer bucketStart;
    private Integer bucketEnd;

    public static VariantResponse fromEntity(Variant variant) {
        return VariantResponse.builder()
                .id(variant.getId())
                .name(variant.getName())
                .value(autoCast(variant.getValue()))
                .weight(variant.getWeight())
                .isControl(variant.isControl())
                .bucketStart(variant.getBucketStart())
                .bucketEnd(variant.getBucketEnd())
                .build();
    }

    private static Object autoCast(String val) {
        if (val == null) return null;
        if ("true".equalsIgnoreCase(val)) return true;
        if ("false".equalsIgnoreCase(val)) return false;
        try {
            if (val.contains(".")) return Double.parseDouble(val);
            return Long.parseLong(val);
        } catch (NumberFormatException e) {
            return val;
        }
    }
}
