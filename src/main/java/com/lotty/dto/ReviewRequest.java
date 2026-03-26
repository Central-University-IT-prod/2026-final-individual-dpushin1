package com.lotty.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReviewRequest {
    @NotBlank(message = "Комментарий или причина обязательны для этого действия")
    private String reason;
}
