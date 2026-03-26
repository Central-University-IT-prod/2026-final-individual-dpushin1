package com.lotty.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.Data;

@Data
public class EventRequest {
    @NotNull private UUID eventId;
    @NotNull private UUID decisionId;
    @NotBlank private String type;
    @NotNull private Instant timestamp;

    private Map<String, Object> properties;
}
