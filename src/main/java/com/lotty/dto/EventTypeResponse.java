package com.lotty.dto;

import com.lotty.entity.EventType;
import java.util.Map;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EventTypeResponse {
    private String key;
    private String name;
    private String description;

    private boolean active;
    private boolean requiresExposure;

    private Map<String, String> fieldSchema;

    // todo хз надо ли возвращать
    private String validationRuleDsl;

    public static EventTypeResponse fromEntity(EventType eventType) {
        return EventTypeResponse.builder()
                .key(eventType.getKey())
                .name(eventType.getName())
                .description(eventType.getDescription())
                .active(eventType.isActive())
                .requiresExposure(eventType.isRequiresExposure())
                .fieldSchema(eventType.getFieldSchema())
                .validationRuleDsl(eventType.getValidationRuleDsl())
                .build();
    }
}
