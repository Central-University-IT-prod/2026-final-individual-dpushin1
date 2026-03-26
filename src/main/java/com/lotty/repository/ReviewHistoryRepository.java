package com.lotty.repository;

import com.lotty.entity.ReviewHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewHistoryRepository extends JpaRepository<ReviewHistory, UUID> {
    List<ReviewHistory> findByExperimentIdOrderByCreatedAtDesc(UUID experimentId);
}
