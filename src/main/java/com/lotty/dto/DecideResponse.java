package com.lotty.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DecideResponse {
    private Object value;
    private UUID decisionId;

    private UUID experimentId;
    private UUID variantId;

    private String exclusionReason;
}
