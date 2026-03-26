package com.lotty.repository;

import com.lotty.entity.Decision;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DecisionRepository
        extends JpaRepository<Decision, UUID>, DecisionRepositoryCustom {
    @Query("SELECT d.id FROM Decision d WHERE d.id IN :ids")
    List<UUID> findAllIdsByList(@Param("ids") Collection<UUID> ids);
}
