package com.lotty.repository;

import com.lotty.entity.Event;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, UUID>, EventRepositoryCustom {
    @Query("SELECT e.idempotencyKey FROM Event e WHERE e.idempotencyKey IN :keys")
    Set<UUID> findAllIdempotencyKeysByList(@Param("keys") Collection<UUID> keys);
}
