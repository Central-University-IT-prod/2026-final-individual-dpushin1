package com.lotty.entity;

import com.github.f4b6a3.uuid.UuidCreator;
import com.lotty.model.GuardrailAction;
import jakarta.persistence.*;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "guardrails")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Guardrail {
    @Id @Builder.Default private UUID id = UuidCreator.getTimeOrderedEpoch();

    @Column(nullable = false)
    private String metricKey;

    @Column(nullable = false)
    private Double threshold;

    @Column(nullable = false)
    private Integer timeWindowMinutes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GuardrailAction action;
}
