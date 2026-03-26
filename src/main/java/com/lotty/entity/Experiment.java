package com.lotty.entity;

import com.github.f4b6a3.uuid.UuidCreator;
import com.lotty.model.ExperimentStatus;
import com.lotty.model.FinishOutcome;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(
        name = "experiments",
        indexes = {@Index(name = "idx_exp_flag_status", columnList = "flag_key, status")})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Experiment {
    @Id @Builder.Default private UUID id = UuidCreator.getTimeOrderedEpoch();

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String flagKey;

    @Enumerated(EnumType.STRING)
    private ExperimentStatus status;

    private Integer audiencePercent;

    @Column(nullable = false)
    private String salt;

    @Column(columnDefinition = "TEXT")
    private String targetingDslRule;

    @Builder.Default private Integer minApprovals = 1;

    private UUID createdBy;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "experiment_id")
    private List<Variant> variants;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @JoinColumn(name = "experiment_id")
    @Builder.Default
    private List<ExperimentApproval> approvals = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER, orphanRemoval = true)
    @JoinColumn(name = "experiment_id")
    @Builder.Default
    private List<Guardrail> guardrails = new ArrayList<>();

    @Version private Long version;

    @Builder.Default private Integer priority = 0;

    private String conflictDomain;

    @Enumerated(EnumType.STRING)
    private FinishOutcome finishOutcome;

    @Column(columnDefinition = "TEXT")
    private String finishComment;

    private String targetMetricKey;

    @CreationTimestamp private Instant createdAt;

    @UpdateTimestamp private Instant updatedAt;
}
