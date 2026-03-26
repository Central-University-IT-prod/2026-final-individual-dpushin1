package com.lotty.service;

import com.lotty.dto.ExperimentResponse;
import com.lotty.dto.FinishExperimentRequest;
import com.lotty.entity.Experiment;
import com.lotty.exception.InvalidExperimentStateException;
import com.lotty.exception.ResourceConflictException;
import com.lotty.exception.ResourceNotFoundException;
import com.lotty.model.ExperimentStatus;
import com.lotty.model.FinishOutcome;
import com.lotty.repository.ExperimentRepository;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExperimentLifecycleService {
    private final DecideService decideService;
    private final ExperimentRepository experimentRepository;

    @Transactional
    public ExperimentResponse submitForReview(UUID experimentId) {
        log.info("Отправка эксперимента на ревью: {}", experimentId);
        Experiment experiment = getExperiment(experimentId);

        if (experiment.getStatus() != ExperimentStatus.DRAFT) {
            log.warn(
                    "Попытка отправить на ревью эксперимент в статусе {}: {}",
                    experiment.getStatus(),
                    experimentId);
            throw new InvalidExperimentStateException("Только DRAFT можно отправить на ревью");
        }

        experiment.setStatus(ExperimentStatus.IN_REVIEW);
        log.info("Эксперимент {} переведен в статус IN_REVIEW", experimentId);
        Experiment saved = experimentRepository.save(experiment);
        return ExperimentResponse.fromEntity(saved);
    }

    @Transactional
    public ExperimentResponse start(UUID experimentId) {
        log.info("Запуск эксперимента: {}", experimentId);
        Experiment experiment = getExperiment(experimentId);
        if (experiment.getStatus() != ExperimentStatus.APPROVED
                && experiment.getStatus() != ExperimentStatus.PAUSED) {
            log.warn(
                    "Попытка запустить эксперимент в статусе {}: {}",
                    experiment.getStatus(),
                    experimentId);
            throw new InvalidExperimentStateException(
                    "Запустить можно только APPROVED или PAUSED эксперимент");
        }

        boolean hasConflict =
                experimentRepository.existsByFlagKeyAndStatusInAndIdNot(
                        experiment.getFlagKey(),
                        List.of(ExperimentStatus.RUNNING, ExperimentStatus.PAUSED),
                        experimentId);

        if (hasConflict) {
            log.error(
                    "Конфликт при запуске эксперимента {}: уже есть активный (или на паузе) эксперимент для флага {}",
                    experimentId,
                    experiment.getFlagKey());
            throw new ResourceConflictException(
                    "Конфликт: Для этого флага уже есть активный или приостановленный эксперимент");
        }

        experiment.setStatus(ExperimentStatus.RUNNING);
        Experiment saved = experimentRepository.saveAndFlush(experiment);
        decideService.evictExperiment(saved.getFlagKey());

        log.info("Эксперимент {} успешно запущен", experimentId);
        return ExperimentResponse.fromEntity(saved);
    }

    @Transactional
    public ExperimentResponse pause(UUID experimentId) {
        log.info("Приостановка эксперимента: {}", experimentId);
        Experiment experiment = getExperiment(experimentId);
        if (experiment.getStatus() != ExperimentStatus.RUNNING) {
            log.warn(
                    "Попытка поставить на паузу неактивный эксперимент {}: {}",
                    experimentId,
                    experiment.getStatus());
            throw new InvalidExperimentStateException("Только RUNNING можно поставить на паузу");
        }

        experiment.setStatus(ExperimentStatus.PAUSED);
        Experiment saved = experimentRepository.saveAndFlush(experiment);
        decideService.evictExperiment(saved.getFlagKey());

        log.info("Эксперимент {} приостановлен", experimentId);
        return ExperimentResponse.fromEntity(saved);
    }

    @Transactional
    public ExperimentResponse rework(UUID experimentId) {
        log.info("Возврат эксперимента на доработку: {}", experimentId);
        Experiment experiment = getExperiment(experimentId);

        // Согласно диаграмме: "Отклонён — может быть переделан и отправлен заново."
        if (experiment.getStatus() != ExperimentStatus.REJECTED) {
            log.warn(
                    "Попытка вернуть на доработку эксперимент в статусе {}: {}",
                    experiment.getStatus(),
                    experimentId);
            throw new InvalidExperimentStateException(
                    "Вернуть на доработку можно только отклоненный эксперимент (REJECTED)");
        }

        experiment.getApprovals().clear();
        experiment.setStatus(ExperimentStatus.DRAFT);
        log.info("Эксперимент {} возвращен в статус DRAFT", experimentId);
        Experiment saved = experimentRepository.save(experiment);
        return ExperimentResponse.fromEntity(saved);
    }

    @Transactional
    public ExperimentResponse finish(UUID experimentId, FinishExperimentRequest finishRequest) {
        FinishOutcome outcome = finishRequest.getFinishOutcome();
        String comment = finishRequest.getComment();

        log.info("Завершение эксперимента: {}", experimentId);
        Experiment experiment = getExperiment(experimentId);
        if (experiment.getStatus() != ExperimentStatus.RUNNING
                && experiment.getStatus() != ExperimentStatus.PAUSED) {
            log.warn(
                    "Запрещенная попытка завершить эксперимент в статусе {}: {}",
                    experiment.getStatus(),
                    experimentId);
            throw new InvalidExperimentStateException(
                    "Завершить можно только активный или приостановленный тест");
        }

        experiment.setStatus(ExperimentStatus.FINISHED);
        experiment.setFinishOutcome(outcome);
        experiment.setFinishComment(comment);
        Experiment saved = experimentRepository.saveAndFlush(experiment);
        decideService.evictExperiment(saved.getFlagKey());

        log.info("Эксперимент {} завершен", experimentId);
        return ExperimentResponse.fromEntity(saved);
    }

    @Transactional
    public ExperimentResponse archive(UUID experimentId) {
        log.info("Архивация эксперимента: {}", experimentId);
        Experiment experiment = getExperiment(experimentId);
        if (experiment.getStatus() != ExperimentStatus.FINISHED) {
            throw new InvalidExperimentStateException(
                    "В архив можно отправить только завершённый эксперимент (FINISHED). Текущий статус: "
                            + experiment.getStatus());
        }

        experiment.setStatus(ExperimentStatus.ARCHIVED);
        Experiment saved = experimentRepository.save(experiment);
        log.info("Эксперимент {} перенесен в архив", experimentId);
        return ExperimentResponse.fromEntity(saved);
    }

    private Experiment getExperiment(UUID id) {
        return experimentRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Эксперимент не найден"));
    }
}
