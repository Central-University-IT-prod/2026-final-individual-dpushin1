package com.lotty.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import lombok.Data;

@Data
public class EventTypeCreateRequest {
    @NotBlank private String key;
    @NotBlank private String name;
    private String description;
    private Boolean active;
    private Boolean requiresExposure;
    private Map<String, String> fieldSchema;
    private String validationRuleDsl;
}
