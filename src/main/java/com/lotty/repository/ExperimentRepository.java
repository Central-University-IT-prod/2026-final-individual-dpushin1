package com.lotty.repository;

import com.lotty.entity.Experiment;
import com.lotty.model.ExperimentStatus;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExperimentRepository extends JpaRepository<Experiment, UUID> {
    // Для гардрейлов чтобы не было N+1 запроса
    @Query(
            "SELECT DISTINCT e FROM Experiment e LEFT JOIN FETCH e.guardrails WHERE e.status = :status")
    List<Experiment> findAllRunningWithGuardrails(@Param("status") ExperimentStatus status);

    Experiment findExperimentByFlagKeyAndStatus(String flagKey, ExperimentStatus status);

    List<Experiment> findAllByStatus(ExperimentStatus status);

    boolean existsByFlagKeyAndStatusInAndIdNot(
            String flagKey, Collection<ExperimentStatus> statuses, UUID id);
}
