package com.lotty.service;

import com.lotty.dto.MetricCreateRequest;
import com.lotty.dto.MetricResponse;
import com.lotty.entity.Metric;
import com.lotty.exception.ResourceConflictException;
import com.lotty.exception.ResourceNotFoundException;
import com.lotty.repository.MetricRepository;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class MetricManagementService {
    private final MetricRepository repository;

    @Transactional
    public MetricResponse createMetric(MetricCreateRequest request) {
        log.info("Создание метрики: {}", request.getKey());
        if (repository.existsById(request.getKey())) {
            throw new ResourceConflictException(
                    "Метрика с ключом " + request.getKey() + " уже существует");
        }

        Metric metric =
                Metric.builder()
                        .key(request.getKey())
                        .name(request.getName())
                        .description(request.getDescription())
                        .calculationRule(request.getCalculationRule())
                        .build();

        return MetricResponse.fromEntity(repository.save(metric));
    }

    @Transactional(readOnly = true)
    public List<MetricResponse> getAllMetrics() {
        return repository.findAll().stream()
                .map(MetricResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public MetricResponse getMetric(String key) {
        return repository
                .findById(key)
                .map(MetricResponse::fromEntity)
                .orElseThrow(() -> new ResourceNotFoundException("Метрика не найдена: " + key));
    }
}
