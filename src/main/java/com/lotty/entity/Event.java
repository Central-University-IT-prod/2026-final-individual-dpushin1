package com.lotty.entity;

import com.github.f4b6a3.uuid.UuidCreator;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
        name = "events",
        indexes = {
            @Index(name = "idx_event_decision", columnList = "decision_id"),
            @Index(name = "idx_event_idempotency", columnList = "idempotency_key", unique = true),
            @Index(name = "idx_event_type_ts", columnList = "type, event_timestamp")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
/*
 Это то, что приходит от клиента по решению, который вариант показать пользователю. Сохраняется в БД для последующего анализа и отчетности
*/
public class Event {
    @Id @Builder.Default private UUID id = UuidCreator.getTimeOrderedEpoch();

    @Column(nullable = false)
    private UUID decisionId;

    @Column(nullable = false, unique = true)
    private UUID idempotencyKey;

    @Column(nullable = false)
    // todo мб перевести на enum
    private String type;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> properties;

    // От клиента (когда фактически произошло событие, например, клик по кнопке)
    private Instant eventTimestamp;

    // Когда сервер получил событие
    @CreationTimestamp
    @Column(updatable = false)
    private Instant receivedAt;
}
