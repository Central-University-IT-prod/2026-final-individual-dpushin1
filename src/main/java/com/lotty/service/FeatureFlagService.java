package com.lotty.service;

import com.lotty.dto.CreateFeatureFlagRequest;
import com.lotty.dto.FeatureFlagResponse;
import com.lotty.dto.UpdateFeatureFlagRequest;
import com.lotty.entity.FeatureFlag;
import com.lotty.exception.ResourceConflictException;
import com.lotty.exception.ResourceNotFoundException;
import com.lotty.exception.ValidationException;
import com.lotty.model.FeatureType;
import com.lotty.repository.FeatureFlagRepository;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class FeatureFlagService {
    private final DecideService decideService;
    private final FeatureFlagRepository flagRepository;

    @Transactional
    public FeatureFlagResponse createFeatureFlag(CreateFeatureFlagRequest request) {
        log.info("Создание нового фича-флага: {}", request.getKey());

        if (flagRepository.existsById(request.getKey())) {
            throw new ResourceConflictException(
                    "Флаг с ключом '" + request.getKey() + "' уже существует");
        }

        FeatureFlag flag =
                FeatureFlag.builder()
                        .key(request.getKey())
                        .defaultValue(request.getDefaultValue().toString())
                        .type(request.getType())
                        .description(request.getDescription())
                        .build();

        return FeatureFlagResponse.fromEntity(flagRepository.save(flag));
    }

    @Transactional
    public FeatureFlagResponse updateFeatureFlag(String key, UpdateFeatureFlagRequest request) {
        log.info("Обновление фича-флага: {}", key);

        FeatureFlag flag =
                flagRepository
                        .findById(key)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Флаг с ключом '" + key + "' не найден"));
        validateValueType(request.getDefaultValue(), flag.getType());

        flag.setDefaultValue(request.getDefaultValue().toString());
        FeatureFlag savedFlag = flagRepository.save(flag);
        decideService.evictFlag(key);

        return FeatureFlagResponse.fromEntity(savedFlag);
    }

    @Transactional(readOnly = true)
    public List<FeatureFlagResponse> getAllFlags() {
        return flagRepository.findAll().stream()
                .map(FeatureFlagResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public FeatureFlagResponse getFlag(String key) {
        FeatureFlag flag =
                flagRepository
                        .findById(key)
                        .orElseThrow(() -> new ResourceNotFoundException("Флаг не найден: " + key));
        return FeatureFlagResponse.fromEntity(flag);
    }

    private void validateValueType(Object value, FeatureType type) {
        boolean isValid = false;
        switch (type) {
            case NUMBER -> isValid = (value instanceof Number);
            case BOOLEAN -> isValid = (value instanceof Boolean);
            case STRING -> isValid = (value instanceof String);
        }

        if (!isValid) {
            log.error("Ошибка валидации типа. Ожидался {}, получено {}", type, value);
            throw new ValidationException(
                    String.format("Значение '%s' не соответствует типу %s", value, type));
        }
    }
}
