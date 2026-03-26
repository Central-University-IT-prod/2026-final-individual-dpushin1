package com.lotty.service;

import com.lotty.dto.*;
import com.lotty.entity.Experiment;
import com.lotty.entity.Guardrail;
import com.lotty.entity.Variant;
import com.lotty.exception.ResourceNotFoundException;
import com.lotty.exception.ValidationException;
import com.lotty.model.ExperimentStatus;
import com.lotty.repository.ExperimentRepository;
import com.lotty.repository.FeatureFlagRepository;
import com.lotty.repository.MetricRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExperimentManagementService {
    private final ExperimentRepository experimentRepository;
    private final FeatureFlagRepository featureFlagRepository;
    private final MetricRepository metricRepository;

    @Transactional
    public ExperimentResponse createDraft(CreateExperimentRequest request, UUID createdBy) {
        log.info("Создание черновика эксперимента для флага: {}", request.getFlagKey());

        if (!featureFlagRepository.existsById(request.getFlagKey())) {
            log.error("Feature flag не найден при создании эксперимента: {}", request.getFlagKey());
            throw new ValidationException("Feature flag не существует: " + request.getFlagKey());
        }

        validateMetricExists(request.getTargetMetricKey());
        validateCommonLogic(request.getVariants(), request.getAudiencePercent());

        Experiment experiment =
                Experiment.builder()
                        .flagKey(request.getFlagKey())
                        .name(request.getName())
                        .status(ExperimentStatus.DRAFT)
                        .audiencePercent(request.getAudiencePercent())
                        .targetingDslRule(request.getTargetingRule())
                        .targetMetricKey(request.getTargetMetricKey())
                        .salt(UUID.randomUUID().toString())
                        .createdBy(createdBy)
                        .minApprovals(
                                request.getMinApprovals() != null ? request.getMinApprovals() : 1)
                        .conflictDomain(request.getConflictDomain())
                        .priority(request.getPriority() != null ? request.getPriority() : 0)
                        .build();

        List<Variant> variants = prepareVariants(request.getVariants());
        experiment.setVariants(variants);
        List<Guardrail> guardrails = prepareGuardrails(request.getGuardrails());
        experiment.setGuardrails(guardrails);

        Experiment saved = experimentRepository.save(experiment);
        log.info("Черновик эксперимента создан, ID: {}", saved.getId());
        return ExperimentResponse.fromEntity(saved);
    }

    @Transactional
    public ExperimentResponse updateDraft(UUID experimentId, UpdateExperimentRequest request) {
        log.info("Обновление черновика эксперимента: {}", experimentId);
        Experiment experiment =
                experimentRepository
                        .findById(experimentId)
                        .orElseThrow(() -> new ResourceNotFoundException("Эксперимент не найден"));

        if (experiment.getStatus() != ExperimentStatus.DRAFT) {
            throw new ValidationException(
                    "Редактировать можно только эксперимент в статусе DRAFT. Текущий статус: "
                            + experiment.getStatus());
        }

        validateMetricExists(request.getTargetMetricKey());
        validateCommonLogic(request.getVariants(), request.getAudiencePercent());

        if (request.getName() != null) experiment.setName(request.getName());
        if (request.getAudiencePercent() != null)
            experiment.setAudiencePercent(request.getAudiencePercent());
        if (request.getTargetingRule() != null)
            experiment.setTargetingDslRule(request.getTargetingRule());
        if (request.getMinApprovals() != null)
            experiment.setMinApprovals(request.getMinApprovals());
        if (request.getConflictDomain() != null)
            experiment.setConflictDomain(request.getConflictDomain());
        if (request.getPriority() != null) experiment.setPriority(request.getPriority());
        if (request.getTargetMetricKey() != null)
            experiment.setTargetMetricKey(request.getTargetMetricKey());

        // Полная замена вариантов с пересчетом бакетов
        experiment.getVariants().clear();
        experiment.getVariants().addAll(prepareVariants(request.getVariants()));

        if (request.getGuardrails() != null) {
            experiment.getGuardrails().clear();
            experiment.getGuardrails().addAll(prepareGuardrails(request.getGuardrails()));
        }

        Experiment saved = experimentRepository.save(experiment);
        return ExperimentResponse.fromEntity(saved);
    }

    private void validateMetricExists(String metricKey) {
        if (metricKey == null || !metricRepository.existsById(metricKey)) {
            log.warn("Попытка использовать несуществующую метрику: {}", metricKey);
            throw new ValidationException(
                    "Целевая метрика '" + metricKey + "' не найдена в каталоге.");
        }
    }

    private void validateCommonLogic(List<VariantRequest> variants, Integer audiencePercent) {
        if (variants == null || variants.isEmpty()) {
            throw new ValidationException("Experiment должен содержать хотя бы один вариант");
        }

        int totalWeight =
                variants.stream().mapToInt(v -> v.getWeight() == null ? 0 : v.getWeight()).sum();
        long controlCount = variants.stream().filter(VariantRequest::isControl).count();

        if (controlCount != 1) {
            log.warn("Некорректное количество контрольных вариантов: {}", controlCount);
            throw new ValidationException("Должен быть ровно один контрольный вариант");
        }

        if (audiencePercent != null && totalWeight != audiencePercent) {
            log.warn(
                    "Суммарный вес вариантов ({}) не совпадает с долей аудитории ({})",
                    totalWeight,
                    audiencePercent);
            throw new ValidationException(
                    String.format(
                            "Суммарный вес вариантов (%d) должен быть равен доле аудитории (%d)",
                            totalWeight, audiencePercent));
        }
    }

    private List<Guardrail> prepareGuardrails(List<GuardrailRequest> guardrailsRequests) {
        if (guardrailsRequests == null || guardrailsRequests.isEmpty()) {
            return new ArrayList<>();
        }
        List<Guardrail> guardrailEntities = new ArrayList<>();
        for (GuardrailRequest dto : guardrailsRequests) {
            if (!metricRepository.existsById(dto.getMetricKey())) {
                throw new ValidationException(
                        "Метрика для guardrail не найдена: " + dto.getMetricKey());
            }

            Guardrail guardrail =
                    Guardrail.builder()
                            .metricKey(dto.getMetricKey())
                            .threshold(dto.getThreshold())
                            .timeWindowMinutes(dto.getWindowMinutes())
                            .action(dto.getAction())
                            .build();

            guardrailEntities.add(guardrail);
        }

        return guardrailEntities;
    }

    private List<Variant> prepareVariants(List<VariantRequest> variantRequests) {
        List<Variant> variants = new ArrayList<>();
        int cumulativeWeight = 0;

        for (VariantRequest dto : variantRequests) {
            Variant.VariantBuilder builder =
                    Variant.builder()
                            .name(dto.getName())
                            .value(dto.getValue().toString())
                            .weight(dto.getWeight())
                            .isControl(dto.isControl());

            if (dto.getWeight() != null && dto.getWeight() > 0) {
                // todo - если доли будут дабл то может быть проблема с округлением..
                int bucketSize = dto.getWeight() * BucketingService.MAX_BUCKETS / 100;

                builder.bucketStart(cumulativeWeight).bucketEnd(cumulativeWeight + bucketSize - 1);

                cumulativeWeight += bucketSize;
            } else {
                builder.bucketStart(null).bucketEnd(null);
            }

            variants.add(builder.build());
        }
        return variants;
    }
}
