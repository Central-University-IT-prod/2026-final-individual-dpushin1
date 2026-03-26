package com.lotty.entity;

import com.github.f4b6a3.uuid.UuidCreator;
import com.lotty.model.ReviewAction;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "review_history")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewHistory {
    @Id @Builder.Default private UUID id = UuidCreator.getTimeOrderedEpoch();

    @Column(nullable = false)
    private UUID experimentId;

    @Column(nullable = false)
    private UUID actorId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ReviewAction action;

    @Column(columnDefinition = "TEXT")
    private String comment;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;
}
