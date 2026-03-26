package com.lotty.service;

import com.lotty.dto.ExperimentResponse;
import com.lotty.entity.Experiment;
import com.lotty.entity.ExperimentApproval;
import com.lotty.entity.ReviewHistory;
import com.lotty.exception.InvalidExperimentStateException;
import com.lotty.exception.ResourceNotFoundException;
import com.lotty.exception.ValidationException;
import com.lotty.model.ExperimentStatus;
import com.lotty.model.ReviewAction;
import com.lotty.repository.ExperimentRepository;
import com.lotty.repository.ReviewHistoryRepository;
import jakarta.transaction.Transactional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExperimentReviewService {
    private final ExperimentRepository experimentRepository;
    private final ReviewHistoryRepository historyRepository;

    private int getEffectiveMinApprovals(Experiment experiment) {
        if (experiment.getMinApprovals() == null || experiment.getMinApprovals() <= 0) {
            return 1;
        }
        return experiment.getMinApprovals();
    }

    @Transactional
    public ExperimentResponse approve(UUID experimentId, UUID approverId, String comment) {
        log.info("Получен апрув для эксперимента {}. Апрувер: {}", experimentId, approverId);
        Experiment experiment = getExperimentInReview(experimentId);

        if (experiment.getCreatedBy() != null && experiment.getCreatedBy().equals(approverId)) {
            throw new ValidationException("Создатель эксперимента не может сам его апрувить");
        }

        boolean alreadyApproved =
                experiment.getApprovals().stream()
                        .anyMatch(a -> a.getApproverId().equals(approverId));
        if (!alreadyApproved) {
            experiment
                    .getApprovals()
                    .add(ExperimentApproval.builder().approverId(approverId).build());
        }

        logReviewHistory(experimentId, approverId, ReviewAction.APPROVED, comment);

        int requiredApprovals = getEffectiveMinApprovals(experiment);
        if (experiment.getApprovals().size() >= requiredApprovals) {
            log.info(
                    "Эксперимент {} набрал необходимое количество апрувов ({}) и переведен в статус APPROVED",
                    experimentId,
                    requiredApprovals);
            experiment.setStatus(ExperimentStatus.APPROVED);
        }

        Experiment saved = experimentRepository.save(experiment);
        return ExperimentResponse.fromEntity(saved);
    }

    @Transactional
    public ExperimentResponse requestChanges(UUID experimentId, UUID approverId, String reason) {
        log.info(
                "Запрошены изменения для эксперимента {}. Автор запроса: {}",
                experimentId,
                approverId);
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("Необходимо указать причину для доработок");
        }
        Experiment experiment = getExperimentInReview(experimentId);

        experiment.setStatus(ExperimentStatus.DRAFT);
        experiment.getApprovals().clear();
        logReviewHistory(experimentId, approverId, ReviewAction.REQUESTED_CHANGES, reason);

        log.info("Эксперимент {} возвращен в DRAFT по запросу изменений", experimentId);
        Experiment saved = experimentRepository.save(experiment);
        return ExperimentResponse.fromEntity(saved);
    }

    @Transactional
    public ExperimentResponse reject(UUID experimentId, UUID approverId, String reason) {
        log.info("Отклонение эксперимента {}. Автор: {}", experimentId, approverId);
        Experiment experiment = getExperimentInReview(experimentId);

        experiment.setStatus(ExperimentStatus.REJECTED);
        logReviewHistory(experimentId, approverId, ReviewAction.REJECTED, reason);

        log.info("Эксперимент {} отклонен (REJECTED)", experimentId);
        Experiment saved = experimentRepository.save(experiment);
        return ExperimentResponse.fromEntity(saved);
    }

    private Experiment getExperimentInReview(UUID id) {
        Experiment experiment =
                experimentRepository
                        .findById(id)
                        .orElseThrow(
                                () -> {
                                    log.error("Эксперимент {} не найден при попытке ревью", id);
                                    return new ResourceNotFoundException("Эксперимент не найден");
                                });

        if (experiment.getStatus() != ExperimentStatus.IN_REVIEW) {
            log.warn(
                    "Попытка ревью эксперимента {} в неверном статусе: {}",
                    id,
                    experiment.getStatus());
            throw new InvalidExperimentStateException(
                    "Эксперимент должен быть в статусе IN_REVIEW");
        }
        return experiment;
    }

    private void logReviewHistory(
            UUID experimentId, UUID actorId, ReviewAction action, String comment) {
        historyRepository.save(
                ReviewHistory.builder()
                        .experimentId(experimentId)
                        .actorId(actorId)
                        .action(action)
                        .comment(comment)
                        .build());
    }
}
