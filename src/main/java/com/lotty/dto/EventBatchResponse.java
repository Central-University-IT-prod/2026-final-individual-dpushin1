package com.lotty.dto;

import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EventBatchResponse {
    private int accepted;
    private int duplicates;
    private int rejected;
    private List<EventError> errors;
}
