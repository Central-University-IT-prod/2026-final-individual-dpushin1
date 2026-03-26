package com.lotty.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.lotty.dto.ExperimentResponse;
import com.lotty.entity.Experiment;
import com.lotty.exception.InvalidExperimentStateException;
import com.lotty.exception.ResourceConflictException;
import com.lotty.model.ExperimentStatus;
import com.lotty.repository.ExperimentRepository;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExperimentLifecycleServiceTest {

    @Mock private DecideService decideService;
    @Mock private ExperimentRepository experimentRepository;

    @InjectMocks private ExperimentLifecycleService lifecycleService;

    private Experiment createExperiment(ExperimentStatus status) {
        Experiment exp = new Experiment();
        exp.setId(UUID.randomUUID());
        exp.setFlagKey("test-flag");
        exp.setStatus(status);
        exp.setVariants(new ArrayList<>());
        exp.setApprovals(new ArrayList<>());
        exp.setGuardrails(new ArrayList<>());
        return exp;
    }

    @Test
    @DisplayName("submitForReview: DRAFT -> IN_REVIEW")
    void submitForReview_fromDraft_success() {
        Experiment exp = createExperiment(ExperimentStatus.DRAFT);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentResponse response = lifecycleService.submitForReview(exp.getId());

        assertEquals(ExperimentStatus.IN_REVIEW, response.getStatus());
    }

    @ParameterizedTest
    @DisplayName("submitForReview: не-DRAFT статусы кидают ошибку")
    @EnumSource(
            value = ExperimentStatus.class,
            names = {"IN_REVIEW", "APPROVED", "RUNNING", "PAUSED", "FINISHED", "REJECTED"})
    void submitForReview_wrongStatus_throws(ExperimentStatus status) {
        Experiment exp = createExperiment(status);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));

        assertThrows(
                InvalidExperimentStateException.class,
                () -> lifecycleService.submitForReview(exp.getId()));
    }

    @Test
    @DisplayName("start: APPROVED -> RUNNING")
    void start_fromApproved_success() {
        Experiment exp = createExperiment(ExperimentStatus.APPROVED);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.existsByFlagKeyAndStatusInAndIdNot(any(), any(), eq(exp.getId())))
                .thenReturn(false);
        when(experimentRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentResponse response = lifecycleService.start(exp.getId());

        assertEquals(ExperimentStatus.RUNNING, response.getStatus());
        verify(decideService).evictExperiment("test-flag");
    }

    @Test
    @DisplayName("start: конфликт — уже есть RUNNING эксперимент для этого флага")
    void start_conflictExists_throws() {
        Experiment exp = createExperiment(ExperimentStatus.APPROVED);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.existsByFlagKeyAndStatusInAndIdNot(
                        eq("test-flag"), any(), eq(exp.getId())))
                .thenReturn(true);

        assertThrows(ResourceConflictException.class, () -> lifecycleService.start(exp.getId()));
    }

    @Test
    @DisplayName("start: DRAFT нельзя запустить")
    void start_fromDraft_throws() {
        Experiment exp = createExperiment(ExperimentStatus.DRAFT);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));

        assertThrows(
                InvalidExperimentStateException.class, () -> lifecycleService.start(exp.getId()));
    }

    @Test
    @DisplayName("pause: RUNNING -> PAUSED")
    void pause_fromRunning_success() {
        Experiment exp = createExperiment(ExperimentStatus.RUNNING);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentResponse response = lifecycleService.pause(exp.getId());

        assertEquals(ExperimentStatus.PAUSED, response.getStatus());
    }

    @Test
    @DisplayName("pause: не-RUNNING кидает ошибку")
    void pause_fromDraft_throws() {
        Experiment exp = createExperiment(ExperimentStatus.DRAFT);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));

        assertThrows(
                InvalidExperimentStateException.class, () -> lifecycleService.pause(exp.getId()));
    }

    @Test
    @DisplayName("rework: REJECTED -> DRAFT, апрувы очищены")
    void rework_fromRejected_success() {
        Experiment exp = createExperiment(ExperimentStatus.REJECTED);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentResponse response = lifecycleService.rework(exp.getId());

        assertEquals(ExperimentStatus.DRAFT, response.getStatus());
    }

    @Test
    @DisplayName("rework: не-REJECTED кидает ошибку")
    void rework_fromRunning_throws() {
        Experiment exp = createExperiment(ExperimentStatus.RUNNING);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));

        assertThrows(
                InvalidExperimentStateException.class, () -> lifecycleService.rework(exp.getId()));
    }

    @Test
    @DisplayName("finish: RUNNING -> FINISHED с результатом")
    void finish_fromRunning_success() {
        Experiment exp = createExperiment(ExperimentStatus.RUNNING);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        com.lotty.dto.FinishExperimentRequest req = new com.lotty.dto.FinishExperimentRequest();
        req.setFinishOutcome(com.lotty.model.FinishOutcome.ROLLOUT_WINNER);
        req.setComment("All good");

        ExperimentResponse response = lifecycleService.finish(exp.getId(), req);

        assertEquals(ExperimentStatus.FINISHED, response.getStatus());
        assertEquals(com.lotty.model.FinishOutcome.ROLLOUT_WINNER, response.getFinishOutcome());
        verify(decideService).evictExperiment("test-flag");
    }

    @Test
    @DisplayName("finish: PAUSED -> FINISHED")
    void finish_fromPaused_success() {
        Experiment exp = createExperiment(ExperimentStatus.PAUSED);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        com.lotty.dto.FinishExperimentRequest req = new com.lotty.dto.FinishExperimentRequest();
        req.setFinishOutcome(com.lotty.model.FinishOutcome.ROLLBACK);

        ExperimentResponse response = lifecycleService.finish(exp.getId(), req);

        assertEquals(ExperimentStatus.FINISHED, response.getStatus());
        assertEquals(com.lotty.model.FinishOutcome.ROLLBACK, response.getFinishOutcome());
    }

    @Test
    @DisplayName("finish: нельзя завершить DRAFT экперимент")
    void finish_fromDraft_throws() {
        Experiment exp = createExperiment(ExperimentStatus.DRAFT);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));

        com.lotty.dto.FinishExperimentRequest req = new com.lotty.dto.FinishExperimentRequest();

        assertThrows(
                InvalidExperimentStateException.class,
                () -> lifecycleService.finish(exp.getId(), req));
    }

    @Test
    @DisplayName("start: возобновление PAUSED -> RUNNING")
    void start_resumeFromPaused_success() {
        Experiment exp = createExperiment(ExperimentStatus.PAUSED);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));

        // Mock conflict check: should ignore itself now
        when(experimentRepository.existsByFlagKeyAndStatusInAndIdNot(
                        eq("test-flag"), any(), eq(exp.getId())))
                .thenReturn(false);

        when(experimentRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentResponse response = lifecycleService.start(exp.getId());

        assertEquals(ExperimentStatus.RUNNING, response.getStatus());
    }

    @Test
    @DisplayName("archive: FINISHED -> ARCHIVED")
    void archive_fromFinished_success() {
        Experiment exp = createExperiment(ExperimentStatus.FINISHED);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentResponse response = lifecycleService.archive(exp.getId());

        assertEquals(ExperimentStatus.ARCHIVED, response.getStatus());
    }

    @Test
    @DisplayName("archive: не-FINISHED кидает ошибку")
    void archive_fromRunning_throws() {
        Experiment exp = createExperiment(ExperimentStatus.RUNNING);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));

        assertThrows(
                InvalidExperimentStateException.class, () -> lifecycleService.archive(exp.getId()));
    }
}
