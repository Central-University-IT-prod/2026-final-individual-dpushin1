package com.lotty.dto;

import com.lotty.entity.ReviewHistory;
import com.lotty.model.ReviewAction;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ReviewHistoryResponse {
    private UUID id;
    private UUID actorId;
    private ReviewAction action;
    private String comment;
    private Instant createdAt;

    public static ReviewHistoryResponse fromEntity(ReviewHistory entity) {
        return ReviewHistoryResponse.builder()
                .id(entity.getId())
                .actorId(entity.getActorId())
                .action(entity.getAction())
                .comment(entity.getComment())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
