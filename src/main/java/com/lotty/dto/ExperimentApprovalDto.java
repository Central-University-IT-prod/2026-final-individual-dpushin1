package com.lotty.dto;

import com.lotty.entity.ExperimentApproval;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ExperimentApprovalDto {
    private UUID approverId;
    private Instant approvedAt;

    public static ExperimentApprovalDto fromEntity(ExperimentApproval experimentApproval) {
        return ExperimentApprovalDto.builder()
                .approverId(experimentApproval.getApproverId())
                .approvedAt(experimentApproval.getApprovedAt())
                .build();
    }
}
