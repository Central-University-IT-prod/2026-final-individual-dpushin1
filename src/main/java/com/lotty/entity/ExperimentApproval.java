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
        name = "experiment_approvals",
        uniqueConstraints = {@UniqueConstraint(columnNames = {"experiment_id", "approver_id"})})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExperimentApproval {
    @Id @Builder.Default private UUID id = UuidCreator.getTimeOrderedEpoch();

    @Column(nullable = false)
    private UUID approverId;

    @CreationTimestamp private Instant approvedAt;
}
