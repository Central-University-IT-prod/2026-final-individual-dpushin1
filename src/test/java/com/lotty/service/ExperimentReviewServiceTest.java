package com.lotty.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.lotty.dto.ExperimentResponse;
import com.lotty.entity.Experiment;
import com.lotty.entity.ExperimentApproval;
import com.lotty.exception.InvalidExperimentStateException;
import com.lotty.exception.ResourceNotFoundException;
import com.lotty.exception.ValidationException;
import com.lotty.model.ExperimentStatus;
import com.lotty.repository.ExperimentRepository;
import com.lotty.repository.ReviewHistoryRepository;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExperimentReviewServiceTest {

    @Mock private ExperimentRepository experimentRepository;
    @Mock private ReviewHistoryRepository historyRepository;

    @InjectMocks private ExperimentReviewService reviewService;

    private Experiment createInReviewExperiment(UUID creatorId, int minApprovals) {
        Experiment exp = new Experiment();
        exp.setId(UUID.randomUUID());
        exp.setFlagKey("test-flag");
        exp.setStatus(ExperimentStatus.IN_REVIEW);
        exp.setCreatedBy(creatorId);
        exp.setMinApprovals(minApprovals);
        exp.setApprovals(new ArrayList<>());
        exp.setVariants(new ArrayList<>());
        exp.setGuardrails(new ArrayList<>());
        return exp;
    }

    @Test
    @DisplayName("Апрув переводит эксперимент в APPROVED при достижении minApprovals")
    void approve_reachesThreshold_setsApproved() {
        UUID creatorId = UUID.randomUUID();
        UUID approverId = UUID.randomUUID();
        Experiment exp = createInReviewExperiment(creatorId, 1);

        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentResponse response = reviewService.approve(exp.getId(), approverId, "ok");

        assertEquals(ExperimentStatus.APPROVED, response.getStatus());
    }

    @Test
    @DisplayName("Апрув НЕ переводит в APPROVED если minApprovals > 1 и только 1 апрув")
    void approve_belowThreshold_staysInReview() {
        UUID creatorId = UUID.randomUUID();
        UUID approverId = UUID.randomUUID();
        Experiment exp = createInReviewExperiment(creatorId, 2);

        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentResponse response = reviewService.approve(exp.getId(), approverId, null);

        assertEquals(ExperimentStatus.IN_REVIEW, response.getStatus());
        assertEquals(1, response.getApprovals().size());
    }

    @Test
    @DisplayName("Fallback: minApprovals=null -> порог = 1")
    void approve_nullMinApprovals_fallbackToOne() {
        UUID creatorId = UUID.randomUUID();
        UUID approverId = UUID.randomUUID();
        Experiment exp = createInReviewExperiment(creatorId, 1);
        exp.setMinApprovals(null); // fallback

        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentResponse response = reviewService.approve(exp.getId(), approverId, null);

        assertEquals(ExperimentStatus.APPROVED, response.getStatus());
    }

    @Test
    @DisplayName("Создатель не может сам апрувить свой эксперимент")
    void approve_selfApprove_throws() {
        UUID creatorId = UUID.randomUUID();
        Experiment exp = createInReviewExperiment(creatorId, 1);
        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));

        assertThrows(
                ValidationException.class,
                () -> reviewService.approve(exp.getId(), creatorId, "lgbt"));
    }

    @Test
    @DisplayName("Повторный апрув от того же юзера не создает дубликат")
    void approve_duplicate_noDuplicateApproval() {
        UUID creatorId = UUID.randomUUID();
        UUID approverId = UUID.randomUUID();
        Experiment exp = createInReviewExperiment(creatorId, 2);
        exp.getApprovals().add(ExperimentApproval.builder().approverId(approverId).build());

        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        reviewService.approve(exp.getId(), approverId, "again");

        assertEquals(1, exp.getApprovals().size());
    }

    @Test
    @DisplayName("Reject переводит эксперимент в REJECTED")
    void reject_setsRejected() {
        UUID creatorId = UUID.randomUUID();
        UUID approverId = UUID.randomUUID();
        Experiment exp = createInReviewExperiment(creatorId, 1);

        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentResponse response =
                reviewService.reject(exp.getId(), approverId, "bad experiment");

        assertEquals(ExperimentStatus.REJECTED, response.getStatus());
    }

    @Test
    @DisplayName("requestChanges: возвращает в DRAFT и очищает апрувы")
    void requestChanges_returnsToDraft() {
        UUID creatorId = UUID.randomUUID();
        UUID reviewerId = UUID.randomUUID();
        Experiment exp = createInReviewExperiment(creatorId, 1);
        // Добавим фейковый апрув, чтобы проверить, что он удалится
        exp.getApprovals().add(ExperimentApproval.builder().approverId(UUID.randomUUID()).build());

        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentResponse response =
                reviewService.requestChanges(exp.getId(), reviewerId, "Fix typo");

        assertEquals(ExperimentStatus.DRAFT, response.getStatus());
        assertTrue(response.getApprovals().isEmpty());
    }

    @Test
    @DisplayName("reject: переводит эксперимент в REJECTED")
    void reject_setsStatusRejected() {
        UUID creatorId = UUID.randomUUID();
        UUID reviewerId = UUID.randomUUID();
        Experiment exp = createInReviewExperiment(creatorId, 1);

        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));
        when(experimentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ExperimentResponse response = reviewService.reject(exp.getId(), reviewerId, "Not useful");

        assertEquals(ExperimentStatus.REJECTED, response.getStatus());
    }

    @Test
    @DisplayName("Request-changes без причины кидает ValidationException")
    void requestChanges_noReason_throws() {
        assertThrows(
                ValidationException.class,
                () -> reviewService.requestChanges(UUID.randomUUID(), UUID.randomUUID(), ""));
    }

    @Test
    @DisplayName("Апрув эксперимента не в статусе IN_REVIEW кидает ошибку")
    void approve_wrongStatus_throws() {
        Experiment exp = createInReviewExperiment(UUID.randomUUID(), 1);
        exp.setStatus(ExperimentStatus.DRAFT);

        when(experimentRepository.findById(exp.getId())).thenReturn(Optional.of(exp));

        assertThrows(
                InvalidExperimentStateException.class,
                () -> reviewService.approve(exp.getId(), UUID.randomUUID(), null));
    }

    @Test
    @DisplayName("Апрув несуществующего эксперимента кидает ResourceNotFoundException")
    void approve_notFound_throws() {
        UUID fakeId = UUID.randomUUID();
        when(experimentRepository.findById(fakeId)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> reviewService.approve(fakeId, UUID.randomUUID(), null));
    }
}
