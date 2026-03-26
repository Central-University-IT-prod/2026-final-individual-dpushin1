package com.lotty.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VariantDto {
    private String name;
    private String value;

    @Min(0)
    @Max(100)
    private Integer weight;

    private boolean isControl;
}
