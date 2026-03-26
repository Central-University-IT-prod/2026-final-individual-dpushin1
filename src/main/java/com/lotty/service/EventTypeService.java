package com.lotty.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.lotty.dto.EventTypeCreateRequest;
import com.lotty.dto.EventTypeResponse;
import com.lotty.dto.EventTypeUpdateRequest;
import com.lotty.entity.EventType;
import com.lotty.exception.ResourceConflictException;
import com.lotty.exception.ResourceNotFoundException;
import com.lotty.repository.EventTypeRepository;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventTypeService {
    private final EventTypeRepository repository;

    private final Cache<String, EventType> typeCache =
            Caffeine.newBuilder().expireAfterWrite(10, TimeUnit.MINUTES).maximumSize(1000).build();

    @Transactional
    public EventTypeResponse create(EventTypeCreateRequest request) {
        log.info("Создание типа события: {}", request.getKey());
        if (repository.existsById(request.getKey())) {
            log.warn("Попытка создать уже существующий тип события: {}", request.getKey());
            throw new ResourceConflictException("Тип события с таким ключом уже существует");
        }

        EventType eventType = createEntity(request);
        EventType saved = repository.save(eventType);
        typeCache.put(saved.getKey(), saved);

        return EventTypeResponse.fromEntity(saved);
    }

    @Transactional
    public EventTypeResponse update(String key, EventTypeUpdateRequest req) {
        log.info("Обновление типа события: {}", key);
        EventType existing =
                repository
                        .findById(key)
                        .orElseThrow(
                                () -> {
                                    log.warn("Тип события не найден для обновления: {}", key);
                                    return new ResourceNotFoundException("Тип события не найден");
                                });

        EventType updated = updateEntity(existing, req);
        EventType saved = repository.save(updated);
        typeCache.put(saved.getKey(), saved);

        return EventTypeResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<EventTypeResponse> getAllEventTypes() {
        return repository.findAll().stream()
                .map(EventTypeResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EventTypeResponse get(String key) {
        return repository
                .findById(key)
                .map(EventTypeResponse::fromEntity)
                .orElseThrow(
                        () -> new ResourceNotFoundException("EventType с таким ключом не найден"));
    }

    @Transactional(readOnly = true)
    public boolean exists(String key) {
        return repository.existsById(key);
    }

    public EventType getCachedType(String key) {
        return typeCache.get(key, k -> repository.findById(k).orElse(null));
    }

    private EventType createEntity(EventTypeCreateRequest req) {
        return EventType.builder()
                .key(req.getKey())
                .name(req.getName())
                .description(req.getDescription())
                .active(req.getActive() != null ? req.getActive() : true)
                .requiresExposure(
                        req.getRequiresExposure() != null ? req.getRequiresExposure() : true)
                .fieldSchema(req.getFieldSchema())
                .validationRuleDsl(req.getValidationRuleDsl())
                .build();
    }

    private EventType updateEntity(EventType existing, EventTypeUpdateRequest req) {
        if (req.getName() != null) existing.setName(req.getName());
        if (req.getDescription() != null) existing.setDescription(req.getDescription());
        if (req.getActive() != null) existing.setActive(req.getActive());
        if (req.getRequiresExposure() != null)
            existing.setRequiresExposure(req.getRequiresExposure());
        if (req.getFieldSchema() != null) existing.setFieldSchema(req.getFieldSchema());
        if (req.getValidationRuleDsl() != null)
            existing.setValidationRuleDsl(req.getValidationRuleDsl());
        return existing;
    }
}
