package com.lotty.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import lombok.Data;

@Data
public class DecideRequest {
    @NotEmpty(message = "Список ключей флагов не может быть пустым")
    private List<String> flagKeys;

    @NotNull(message = "Entity ID обязателен")
    private String entityId;

    private Map<String, Object> context;
}
