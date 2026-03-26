package com.lotty.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VariantRequest {
    @NotBlank(message = "Название варианта обязательно")
    private String name;

    @NotNull(message = "Значение варианта обязательно")
    private Object value;

    @Min(0)
    @Max(100)
    private Integer weight;

    private boolean isControl;
}
