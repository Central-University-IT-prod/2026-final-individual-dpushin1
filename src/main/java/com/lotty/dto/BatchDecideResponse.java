package com.lotty.dto;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class BatchDecideResponse {
    private Map<String, DecideResponse> decisions;
}
