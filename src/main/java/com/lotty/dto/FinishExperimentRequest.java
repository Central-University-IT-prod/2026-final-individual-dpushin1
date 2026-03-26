package com.lotty.dto;

import com.lotty.model.FinishOutcome;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FinishExperimentRequest {
    @NotNull private FinishOutcome finishOutcome;
    @NotBlank private String comment;
}
