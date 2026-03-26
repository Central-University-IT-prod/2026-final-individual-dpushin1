package com.lotty.service;

import com.lotty.entity.Experiment;
import com.lotty.entity.Guardrail;
import com.lotty.entity.GuardrailHistory;
import com.lotty.model.ExperimentStatus;
import com.lotty.model.FinishOutcome;
import com.lotty.model.GuardrailAction;
import com.lotty.repository.ExperimentRepository;
import com.lotty.repository.GuardrailHistoryRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class GuardrailCheckerService {
    private final ExperimentRepository experimentRepository;
    private final GuardrailHistoryRepository historyRepository;
    private final MetricService metricService;
    private final DecideService decideService;
    private final TransactionTemplate transactionTemplate;

    private record GroupKey(String metricKey, int timeWindowMinutes) {}

    private record GuardrailContext(Experiment experiment, Guardrail guardrail) {}

    @Scheduled(fixedDelayString = "60000")
    public void checkAllGuardrails() {
        log.trace("Плановая проверка гардрейлов для всех экспериментов");
        List<Experiment> runningExperiments =
                experimentRepository.findAllRunningWithGuardrails(ExperimentStatus.RUNNING);

        Map<GroupKey, List<GuardrailContext>> groups = new HashMap<>();
        Map<GroupKey, Map<UUID, String>> groupExpToFlag = new HashMap<>();

        for (Experiment exp : runningExperiments) {
            if (exp.getGuardrails() == null || exp.getGuardrails().isEmpty()) {
                continue;
            }

            for (Guardrail g : exp.getGuardrails()) {
                GroupKey key = new GroupKey(g.getMetricKey(), g.getTimeWindowMinutes());

                groups.computeIfAbsent(key, k -> new ArrayList<>())
                        .add(new GuardrailContext(exp, g));

                groupExpToFlag
                        .computeIfAbsent(key, k -> new HashMap<>())
                        .put(exp.getId(), exp.getFlagKey());
            }
        }
        if (groups.isEmpty()) return;

        Set<UUID> alreadyTriggered = new HashSet<>();
        Instant now = Instant.now();

        for (Map.Entry<GroupKey, List<GuardrailContext>> entry : groups.entrySet()) {
            GroupKey key = entry.getKey();
            Instant end = now;
            Instant start = end.minus(key.timeWindowMinutes(), ChronoUnit.MINUTES);

            Map<UUID, Map<String, Double>> results;
            try {
                results =
                        metricService.calculateMetricBatch(
                                key.metricKey(), groupExpToFlag.get(key), start, end);
            } catch (Exception e) {
                log.error(
                        "Ошибка батчевого расчёта guardrail метрики '{}' (windowTime = {} мин): {}",
                        key.metricKey(),
                        key.timeWindowMinutes(),
                        e.getMessage());
                continue;
            }

            for (GuardrailContext ctx : entry.getValue()) {
                UUID expId = ctx.experiment().getId();
                if (alreadyTriggered.contains(expId)) continue;

                Map<String, Double> variants = results.getOrDefault(expId, Map.of());

                for (Map.Entry<String, Double> variant : variants.entrySet()) {
                    if ("DEFAULT".equals(variant.getKey())) continue;

                    if (variant.getValue() > ctx.guardrail().getThreshold()) {
                        log.warn(
                                "Сработал GUARDRAIL! Эксперимент: {}, Метрика: {}, Значение: {} > Порог: {}",
                                expId,
                                ctx.guardrail().getMetricKey(),
                                variant.getValue(),
                                ctx.guardrail().getThreshold());

                        triggerGuardrailInTransaction(
                                ctx.experiment(), ctx.guardrail(), variant.getValue());
                        alreadyTriggered.add(expId);
                        break;
                    }
                }
            }
        }
    }

    private void triggerGuardrailInTransaction(
            Experiment exp, Guardrail guardrail, Double actualValue) {
        transactionTemplate.executeWithoutResult(
                status -> {
                    if (GuardrailAction.PAUSE.equals(guardrail.getAction())) {
                        exp.setStatus(ExperimentStatus.PAUSED);
                    } else if (GuardrailAction.ROLLBACK.equals(guardrail.getAction())) {
                        exp.setStatus(ExperimentStatus.FINISHED);
                        exp.setFinishOutcome(FinishOutcome.ROLLBACK);
                        exp.setFinishComment(
                                "Guardrail вызвал автоматический откат по метрике: "
                                        + guardrail.getMetricKey());
                    }

                    experimentRepository.save(exp);

                    GuardrailHistory history =
                            GuardrailHistory.builder()
                                    .experimentId(exp.getId())
                                    .metricKey(guardrail.getMetricKey())
                                    .threshold(guardrail.getThreshold())
                                    .actualValue(actualValue)
                                    .timeWindowMinutes(guardrail.getTimeWindowMinutes())
                                    .actionTaken(guardrail.getAction())
                                    .build();

                    historyRepository.save(history);
                });

        decideService.evictExperiment(exp.getFlagKey());
        log.info("Эксперимент {} успешно остановлен по гардрейлу", exp.getId());
    }
}
