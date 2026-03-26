package com.lotty.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.lotty.dto.CreateExperimentRequest;
import com.lotty.dto.ExperimentResponse;
import com.lotty.dto.UpdateExperimentRequest;
import com.lotty.dto.VariantRequest;
import com.lotty.entity.Experiment;
import com.lotty.exception.ValidationException;
import com.lotty.model.ExperimentStatus;
import com.lotty.repository.ExperimentRepository;
import com.lotty.repository.FeatureFlagRepository;
import com.lotty.repository.MetricRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExperimentManagementServiceTest {

    @Mock private ExperimentRepository experimentRepository;
    @Mock private FeatureFlagRepository featureFlagRepository;
    @Mock private MetricRepository metricRepository;

    @InjectMocks private ExperimentManagementService managementService;

    @Test
    @DisplayName("Создание эксперимента без контрольного варианта кидает ошибку")
    void createDraft_noControlVariant_throws() {
        when(featureFlagRepository.existsById("flag")).thenReturn(true);
        when(metricRepository.existsById("metric")).thenReturn(true);

        CreateExperimentRequest request = new CreateExperimentRequest();
        request.setFlagKey("flag");
        request.setTargetMetricKey("metric");
        request.setAudiencePercent(100);
        request.setVariants(
                List.of(
                        new VariantRequest("A", "val-a", 50, false),
                        new VariantRequest("B", "val-b", 50, false)));

        assertThrows(
                ValidationException.class,
                () -> managementService.createDraft(request, UUID.randomUUID()));
    }

    @Test
    @DisplayName("Создание эксперимента с двумя контрольными вариантами кидает ошибку")
    void createDraft_twoControlVariants_throws() {
        when(featureFlagRepository.existsById("flag")).thenReturn(true);
        when(metricRepository.existsById("metric")).thenReturn(true);

        CreateExperimentRequest request = new CreateExperimentRequest();
        request.setFlagKey("flag");
        request.setTargetMetricKey("metric");
        request.setAudiencePercent(100);
        request.setVariants(
                List.of(
                        new VariantRequest("A", "val-a", 50, true),
                        new VariantRequest("B", "val-b", 50, true)));

        assertThrows(
                ValidationException.class,
                () -> managementService.createDraft(request, UUID.randomUUID()));
    }

    @Test
    @DisplayName("Создание эксперимента с несуществующим флагом кидает ошибку")
    void createDraft_flagNotFound_throws() {
        when(featureFlagRepository.existsById("nonexistent")).thenReturn(false);

        CreateExperimentRequest request = new CreateExperimentRequest();
        request.setFlagKey("nonexistent");
        request.setTargetMetricKey("metric");
        request.setVariants(List.of(new VariantRequest("A", "val", 50, true)));

        assertThrows(
                ValidationException.class,
                () -> managementService.createDraft(request, UUID.randomUUID()));
    }

    @Test
    @DisplayName("Создание эксперимента: сумма весов != audiencePercent кидает ошибку")
    void createDraft_weightMismatch_throws() {
        when(featureFlagRepository.existsById("flag")).thenReturn(true);
        when(metricRepository.existsById("metric")).thenReturn(true);

        CreateExperimentRequest request = new CreateExperimentRequest();
        request.setFlagKey("flag");
        request.setTargetMetricKey("metric");
        request.setAudiencePercent(50);
        request.setVariants(
                List.of(
                        new VariantRequest("Control", "default", 25, true),
                        new VariantRequest("Treatment", "new", 50, false) // 25+50=75 != 50
                        ));

        assertThrows(
                ValidationException.class,
                () -> managementService.createDraft(request, UUID.randomUUID()));
    }

    @Test
    @DisplayName("Создание эксперимента с пустым списком вариантов кидает ошибку")
    void createDraft_noVariants_throws() {
        when(featureFlagRepository.existsById("flag")).thenReturn(true);
        when(metricRepository.existsById("metric")).thenReturn(true);

        CreateExperimentRequest request = new CreateExperimentRequest();
        request.setFlagKey("flag");
        request.setTargetMetricKey("metric");
        request.setVariants(List.of());

        assertThrows(
                ValidationException.class,
                () -> managementService.createDraft(request, UUID.randomUUID()));
    }

    @Test
    @DisplayName("Успешное создание эксперимента")
    void createDraft_validRequest_success() {
        when(featureFlagRepository.existsById("flag")).thenReturn(true);
        when(metricRepository.existsById("metric")).thenReturn(true);
        when(experimentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CreateExperimentRequest request = new CreateExperimentRequest();
        request.setFlagKey("flag");
        request.setTargetMetricKey("metric");
        request.setAudiencePercent(100);
        request.setVariants(
                List.of(
                        new VariantRequest("Control", "default", 50, true),
                        new VariantRequest("Treatment", "new", 50, false)));

        ExperimentResponse response = managementService.createDraft(request, UUID.randomUUID());

        assertNotNull(response);
        assertEquals("flag", response.getFlagKey());
        assertEquals(2, response.getVariants().size());
    }

    @Test
    @DisplayName("Создание эксперимента с несуществующей метрикой кидает ошибку")
    void createDraft_metricNotFound_throws() {
        when(featureFlagRepository.existsById("flag")).thenReturn(true);
        when(metricRepository.existsById("bad-metric")).thenReturn(false);

        CreateExperimentRequest request = new CreateExperimentRequest();
        request.setFlagKey("flag");
        request.setTargetMetricKey("bad-metric");
        request.setVariants(List.of(new VariantRequest("A", "val", 50, true)));

        assertThrows(
                ValidationException.class,
                () -> managementService.createDraft(request, UUID.randomUUID()));
    }

    @Test
    @DisplayName("updateDraft: можно обновить только DRAFT")
    void updateDraft_wrongStatus_throws() {
        Experiment exp = new Experiment();
        exp.setId(UUID.randomUUID());
        exp.setStatus(ExperimentStatus.IN_REVIEW);

        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));

        UpdateExperimentRequest req = new UpdateExperimentRequest();
        assertThrows(
                ValidationException.class, () -> managementService.updateDraft(exp.getId(), req));
    }

    @Test
    @DisplayName("updateDraft: валидация срабатывает при обновлении (нет контрольной группы)")
    void updateDraft_validation_runs() {
        Experiment exp = new Experiment();
        exp.setId(UUID.randomUUID());
        exp.setStatus(ExperimentStatus.DRAFT);
        exp.setTargetMetricKey("metric");
        exp.setVariants(new ArrayList<>());
        exp.setGuardrails(new ArrayList<>());

        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(metricRepository.existsById("metric")).thenReturn(true);

        UpdateExperimentRequest req = new UpdateExperimentRequest();
        req.setTargetMetricKey("metric");
        req.setAudiencePercent(100);
        req.setVariants(
                List.of(
                        new VariantRequest("A", "val", 50, false), // No control
                        new VariantRequest("B", "val", 50, false)));

        assertThrows(
                ValidationException.class, () -> managementService.updateDraft(exp.getId(), req));
    }
}
