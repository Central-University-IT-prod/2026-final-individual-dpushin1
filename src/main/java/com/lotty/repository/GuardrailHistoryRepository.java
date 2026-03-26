package com.lotty.repository;

import com.lotty.entity.GuardrailHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GuardrailHistoryRepository extends JpaRepository<GuardrailHistory, UUID> {
    List<GuardrailHistory> findByExperimentIdOrderByTriggeredAtDesc(UUID experimentId);
}
