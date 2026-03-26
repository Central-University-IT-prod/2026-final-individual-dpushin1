package com.lotty.service;

import com.lotty.entity.EventType;
import com.lotty.entity.Experiment;
import com.lotty.entity.Metric;
import com.lotty.exception.ResourceNotFoundException;
import com.lotty.exception.ValidationException;
import com.lotty.model.metric.*;
import com.lotty.repository.ExperimentRepository;
import com.lotty.repository.MetricRepository;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class MetricService {
    private final MetricRepository metricRepository;
    private final ExperimentRepository experimentRepository;
    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final EventTypeService eventTypeService;

    private static final String DEFAULT_EXPOSURE_TYPE = "exposure";

    public Map<String, Double> calculateMetric(
            String metricKey, UUID experimentId, Instant start, Instant end) {
        Map<UUID, Map<String, Double>> batchResult =
                calculateMetricBatch(
                        metricKey, Collections.singletonList(experimentId), start, end);
        return batchResult.getOrDefault(experimentId, Collections.emptyMap());
    }

    public Map<UUID, Map<String, Double>> calculateMetricBatch(
            String metricKey, List<UUID> experimentIds, Instant start, Instant end) {
        List<Experiment> experiments = experimentRepository.findAllById(experimentIds);
        Map<UUID, String> expToFlag =
                experiments.stream()
                        .collect(Collectors.toMap(Experiment::getId, Experiment::getFlagKey));

        return calculateMetricBatch(metricKey, expToFlag, start, end);
    }

    // Для Guardrails
    public Map<UUID, Map<String, Double>> calculateMetricBatch(
            String metricKey, Map<UUID, String> expToFlag, Instant start, Instant end) {
        if (expToFlag.isEmpty()) return Collections.emptyMap();
        Metric metric =
                metricRepository
                        .findById(metricKey)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Метрика не найдена: " + metricKey));

        List<UUID> expIds = new ArrayList<>(expToFlag.keySet());
        Set<String> flagKeys = new HashSet<>(expToFlag.values());

        return switch (metric.getCalculationRule()) {
            case CountRule r -> calculateCountBatch(r, expIds, flagKeys, expToFlag, start, end);
            case SumRule r -> calculateSumBatch(r, expIds, flagKeys, expToFlag, start, end);
            case MeanRule r -> calculateMeanBatch(r, expIds, flagKeys, expToFlag, start, end);
            case RatioRule r -> calculateRatioBatch(r, expIds, flagKeys, expToFlag, start, end);
            case PercentileRule r ->
                    calculatePercentileBatch(r, expIds, flagKeys, expToFlag, start, end);
        };
    }

    private String getAttributionClause(String targetEvent, String exposureTypeVar) {
        EventType type = eventTypeService.getCachedType(targetEvent);

        // Если в конфиге эвента стоит requiresExposure = true, добавляем проверку на наличие
        // необоходимого события (по дефолту - DEFAULT_EXPOSURE_TYPE)  для того же decision_id
        if (type != null && type.isRequiresExposure()) {
            return String.format(
                    " AND EXISTS (SELECT 1 FROM events e_exp WHERE e_exp.decision_id = d.id AND e_exp.type = :%s)",
                    exposureTypeVar);
        }
        return "";
    }

    // 1. COUNT (Количество событий)
    private Map<UUID, Map<String, Double>> calculateCountBatch(
            CountRule rule,
            List<UUID> expIds,
            Set<String> flagKeys,
            Map<UUID, String> expToFlag,
            Instant start,
            Instant end) {
        String sql =
                """
                SELECT d.flag_key, d.experiment_id,
                       COALESCE(CAST(d.variant_id AS VARCHAR), 'DEFAULT') as variant_key,
                       COUNT(e.id) as val
                FROM decisions d
                JOIN events e ON d.id = e.decision_id
                WHERE (d.experiment_id IN (:expIds) OR (d.experiment_id IS NULL AND d.flag_key IN (:flagKeys)))
                  AND e.event_timestamp >= :start AND e.event_timestamp < :end
                  AND e.type = :eventType
                """
                        + getAttributionClause(rule.targetEvent(), "expType")
                        + " GROUP BY 1, 2, 3";

        return executeBatchQuery(
                sql,
                expIds,
                flagKeys,
                expToFlag,
                start,
                end,
                Map.of("eventType", rule.targetEvent(), "expType", DEFAULT_EXPOSURE_TYPE));
    }

    // 2. SUM (Сумма поля)
    private Map<UUID, Map<String, Double>> calculateSumBatch(
            SumRule rule,
            List<UUID> expIds,
            Set<String> flagKeys,
            Map<UUID, String> expToFlag,
            Instant start,
            Instant end) {
        validateFieldPath(rule.valuePath());
        String sql =
                String.format(
                        """
                    SELECT d.flag_key, d.experiment_id,
                        COALESCE(CAST(d.variant_id AS VARCHAR), 'DEFAULT') as variant_key,
                        COALESCE(SUM(CAST(e.properties->>'%s' AS numeric)), 0) as val
                    FROM decisions d
                    JOIN events e ON d.id = e.decision_id
                    WHERE (d.experiment_id IN (:expIds) OR (d.experiment_id IS NULL AND d.flag_key IN (:flagKeys)))
                      AND e.event_timestamp >= :start AND e.event_timestamp < :end
                      AND e.type = :eventType
                      %s
                    GROUP BY 1, 2, 3
                """,
                        rule.valuePath(), getAttributionClause(rule.targetEvent(), "expType"));

        return executeBatchQuery(
                sql,
                expIds,
                flagKeys,
                expToFlag,
                start,
                end,
                Map.of("eventType", rule.targetEvent(), "expType", DEFAULT_EXPOSURE_TYPE));
    }

    // 3. MEAN (Среднее значение)
    private Map<UUID, Map<String, Double>> calculateMeanBatch(
            MeanRule rule,
            List<UUID> expIds,
            Set<String> flagKeys,
            Map<UUID, String> expToFlag,
            Instant start,
            Instant end) {
        validateFieldPath(rule.valuePath());
        String sql =
                String.format(
                        """
                    SELECT d.flag_key, d.experiment_id,
                        COALESCE(CAST(d.variant_id AS VARCHAR), 'DEFAULT') as variant_key,
                        COALESCE(AVG(CAST(e.properties->>'%s' AS numeric)), 0) as val
                    FROM decisions d
                    JOIN events e ON d.id = e.decision_id
                    WHERE (d.experiment_id IN (:expIds) OR (d.experiment_id IS NULL AND d.flag_key IN (:flagKeys)))
                      AND e.event_timestamp >= :start AND e.event_timestamp < :end
                      AND e.type = :eventType
                      %s
                    GROUP BY 1, 2, 3
                """,
                        rule.valuePath(), getAttributionClause(rule.targetEvent(), "expType"));

        return executeBatchQuery(
                sql,
                expIds,
                flagKeys,
                expToFlag,
                start,
                end,
                Map.of("eventType", rule.targetEvent(), "expType", DEFAULT_EXPOSURE_TYPE));
    }

    // 4. RATIO (Конверсия: Числитель / Знаменатель)
    private Map<UUID, Map<String, Double>> calculateRatioBatch(
            RatioRule rule,
            List<UUID> expIds,
            Set<String> flagKeys,
            Map<UUID, String> expToFlag,
            Instant start,
            Instant end) {
        String sql =
                """
                SELECT d.flag_key, d.experiment_id,
                    COALESCE(CAST(d.variant_id AS VARCHAR), 'DEFAULT') as variant_key,
                    CASE
                        WHEN COUNT(DISTINCT e_denom.decision_id) = 0 THEN 0
                        ELSE CAST(COUNT(DISTINCT e_num.decision_id) AS float) / COUNT(DISTINCT e_denom.decision_id)
                    END as val
                FROM decisions d
                LEFT JOIN events e_denom ON d.id = e_denom.decision_id AND e_denom.type = :denomType AND e_denom.event_timestamp >= :start AND e_denom.event_timestamp < :end
                LEFT JOIN events e_num ON d.id = e_num.decision_id AND e_num.type = :numType AND e_num.event_timestamp >= :start AND e_num.event_timestamp < :end
                """
                        + getAttributionClause(rule.numeratorEvent(), "denomType")
                        + """
                    WHERE (d.experiment_id IN (:expIds) OR (d.experiment_id IS NULL AND d.flag_key IN (:flagKeys)))
                    GROUP BY 1, 2, 3
                """;

        return executeBatchQuery(
                sql,
                expIds,
                flagKeys,
                expToFlag,
                start,
                end,
                Map.of("denomType", rule.denominatorEvent(), "numType", rule.numeratorEvent()));
    }

    // 5. PERCENTILE (Для P95 Latency)
    private Map<UUID, Map<String, Double>> calculatePercentileBatch(
            PercentileRule rule,
            List<UUID> expIds,
            Set<String> flagKeys,
            Map<UUID, String> expToFlag,
            Instant start,
            Instant end) {
        validateFieldPath(rule.valuePath());
        String sql =
                String.format(
                        """
                    SELECT d.flag_key, d.experiment_id,
                           COALESCE(CAST(d.variant_id AS VARCHAR), 'DEFAULT') as variant_key,
                           PERCENTILE_CONT(:p) WITHIN GROUP (ORDER BY CAST(e.properties->>'%s' AS numeric)) as val
                    FROM decisions d
                    JOIN events e ON d.id = e.decision_id
                    WHERE (d.experiment_id IN (:expIds) OR (d.experiment_id IS NULL AND d.flag_key IN (:flagKeys)))
                      AND e.event_timestamp >= :start AND e.event_timestamp < :end
                      AND e.type = :eventType
                      %s
                    GROUP BY 1, 2, 3
                """,
                        rule.valuePath(), getAttributionClause(rule.targetEvent(), "expType"));

        return executeBatchQuery(
                sql,
                expIds,
                flagKeys,
                expToFlag,
                start,
                end,
                Map.of(
                        "eventType",
                        rule.targetEvent(),
                        "expType",
                        DEFAULT_EXPOSURE_TYPE,
                        "p",
                        rule.percentile()));
    }

    private static void validateFieldPath(String rule) {
        if (!rule.matches("^[a-zA-Z0-9_]+$")) {
            throw new ValidationException("Недопустимое имя поля: " + rule);
        }
    }

    private Map<UUID, Map<String, Double>> executeBatchQuery(
            String sql,
            List<UUID> expIds,
            Set<String> flagKeys,
            Map<UUID, String> expToFlag,
            Instant start,
            Instant end,
            Map<String, Object> params) {
        MapSqlParameterSource parameters = new MapSqlParameterSource();
        parameters.addValue("expIds", expIds);
        parameters.addValue("flagKeys", flagKeys);
        parameters.addValue("start", java.sql.Timestamp.from(start));
        parameters.addValue("end", java.sql.Timestamp.from(end));
        params.forEach(parameters::addValue);

        // Инвертируем мапу: flagKey -> experimentId (т.к. флаг уникален для активного теста)
        Map<String, UUID> flagToActiveExp = new HashMap<>();
        expToFlag.forEach((id, flag) -> flagToActiveExp.put(flag, id));

        Map<UUID, Map<String, Double>> finalResults = new HashMap<>();
        expIds.forEach(id -> finalResults.put(id, new HashMap<>()));

        jdbcTemplate.query(
                sql,
                parameters,
                rs -> {
                    String flagKey = rs.getString("flag_key");
                    UUID expId = (UUID) rs.getObject("experiment_id");
                    String variantKey = rs.getString("variant_key");
                    Double val = rs.getDouble("val");

                    if (expId != null) {
                        finalResults.get(expId).put(variantKey, val);
                    } else {
                        // Если это default, при чем один флаг кей - один запущенный эксперимент
                        UUID targetExpId = flagToActiveExp.get(flagKey);
                        if (targetExpId != null) {
                            finalResults.get(targetExpId).put("DEFAULT", val);
                        }
                    }
                });
        return finalResults;
    }
}
