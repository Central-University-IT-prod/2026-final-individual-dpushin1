package com.lotty.service;

import com.lotty.dto.ExperimentReportResponse;
import com.lotty.entity.Experiment;
import com.lotty.exception.ResourceNotFoundException;
import com.lotty.repository.ExperimentRepository;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {
    private final ExperimentRepository experimentRepository;
    private final MetricService metricService;

    @Transactional(readOnly = true)
    public ExperimentReportResponse generateExperimentReport(
            UUID experimentId, Instant from, Instant to) {
        log.info(
                "Генерация сводного отчета для эксперимента {} за период {} - {}",
                experimentId,
                from,
                to);
        Experiment experiment =
                experimentRepository
                        .findById(experimentId)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Эксперимент не найден: " + experimentId));
        Set<String> metricKeysToCalculate = new HashSet<>();
        if (experiment.getTargetMetricKey() != null) {
            metricKeysToCalculate.add(experiment.getTargetMetricKey());
        }
        if (experiment.getGuardrails() != null) {
            experiment.getGuardrails().forEach(g -> metricKeysToCalculate.add(g.getMetricKey()));
        }

        Map<String, Map<String, Double>> results = new HashMap<>();

        for (String metricKey : metricKeysToCalculate) {
            try {
                Map<String, Double> metricResult =
                        metricService.calculateMetric(metricKey, experimentId, from, to);
                results.put(metricKey, metricResult);
            } catch (Exception e) {
                log.error(
                        "Ошибка при расчете метрики {} для отчета: {}", metricKey, e.getMessage());
                results.put(metricKey, Collections.emptyMap());
            }
        }

        return ExperimentReportResponse.builder()
                .experimentId(experimentId)
                .targetMetricKey(experiment.getTargetMetricKey())
                .from(from)
                .to(to)
                .metrics(results)
                .build();
    }
}
