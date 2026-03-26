package com.lotty.dto;

import com.lotty.model.FeatureType;
import com.lotty.validation.ValidFeatureFlagValue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@ValidFeatureFlagValue
public class CreateFeatureFlagRequest {
    @NotBlank(message = "Ключ флага не может быть пустым")
    private String key;

    @NotNull(message = "Дефолтное значение обязательно")
    private Object defaultValue;

    @NotNull(message = "Тип флага обязателен")
    private FeatureType type;

    private String description;
}
