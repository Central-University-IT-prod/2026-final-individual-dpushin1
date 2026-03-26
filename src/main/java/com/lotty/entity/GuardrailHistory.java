package com.lotty.entity;

import com.github.f4b6a3.uuid.UuidCreator;
import com.lotty.model.GuardrailAction;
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
        name = "guardrail_history",
        indexes = {@Index(name = "idx_guardrail_hist_exp", columnList = "experiment_id")})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GuardrailHistory {
    @Id @Builder.Default private UUID id = UuidCreator.getTimeOrderedEpoch();

    @Column(nullable = false)
    private UUID experimentId;

    @Column(nullable = false)
    private String metricKey;

    @Column(nullable = false)
    private Double threshold;

    @Column(nullable = false)
    private Double actualValue;

    @Column(nullable = false)
    private Integer timeWindowMinutes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GuardrailAction actionTaken;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant triggeredAt;
}
