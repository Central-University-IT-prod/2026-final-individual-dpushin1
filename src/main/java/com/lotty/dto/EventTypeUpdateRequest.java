package com.lotty.dto;

import java.util.Map;
import lombok.Data;

@Data
public class EventTypeUpdateRequest {
    private String name;
    private String description;
    private Boolean active;
    private Boolean requiresExposure;
    private Map<String, String> fieldSchema;
    private String validationRuleDsl;
}
