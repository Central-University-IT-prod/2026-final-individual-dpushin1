package com.lotty.entity;

import com.github.f4b6a3.uuid.UuidCreator;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(
        name = "decisions",
        indexes = {
            @Index(name = "idx_decisions_exp_id", columnList = "experiment_id"),
            @Index(name = "idx_decisions_flag_v_id", columnList = "flag_key, experiment_id")
        })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Decision {
    @Id @Builder.Default private UUID id = UuidCreator.getTimeOrderedEpoch();

    @Column(nullable = false)
    private String flagKey;

    private UUID experimentId;
    private UUID variantId;

    @Column(nullable = false)
    private String entityId;

    private String exclusionReason;

    @Column(updatable = false)
    @CreationTimestamp
    private Instant createdAt;
}
