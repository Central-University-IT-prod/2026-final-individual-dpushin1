package com.lotty.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateFeatureFlagRequest {
    @NotNull(message = "Дефолтное значение обязательно")
    private Object defaultValue;
}
