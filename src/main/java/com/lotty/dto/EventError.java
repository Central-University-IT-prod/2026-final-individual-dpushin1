package com.lotty.dto;

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class EventError {
    private UUID eventId;
    private String reason;
}
