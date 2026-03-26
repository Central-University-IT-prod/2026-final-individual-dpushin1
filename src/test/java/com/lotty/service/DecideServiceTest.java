package com.lotty.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

import com.lotty.dto.BatchDecideResponse;
import com.lotty.dto.DecideRequest;
import com.lotty.dto.DecideResponse;
import com.lotty.entity.Experiment;
import com.lotty.entity.FeatureFlag;
import com.lotty.entity.Variant;
import com.lotty.model.ExperimentStatus;
import com.lotty.model.FeatureType;
import com.lotty.repository.DecisionRepository;
import com.lotty.repository.ExperimentRepository;
import com.lotty.repository.FeatureFlagRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
class DecideServiceTest {

    @Mock private FeatureFlagRepository flagRepository;
    @Mock private ExperimentRepository experimentRepository;
    @Mock private DecisionRepository decisionRepository;
    @Mock private BucketingService bucketingService;
    @Mock private TargetingService targetingService;
    @Mock private TransactionTemplate transactionTemplate;

    @InjectMocks private DecideService decideService;

    private FeatureFlag flag;
    private Experiment experiment;
    private DecideRequest request;

    @BeforeEach
    void setUp() {
        flag =
                FeatureFlag.builder()
                        .key("button_color")
                        .defaultValue("blue")
                        .type(FeatureType.STRING)
                        .build();

        request = new DecideRequest();
        request.setFlagKeys(List.of("button_color"));
        request.setEntityId("user_123");

        UUID experimentId = UUID.randomUUID();

        Variant v1 =
                Variant.builder()
                        .id(UUID.randomUUID())
                        .isControl(true)
                        .name("A")
                        .value("red")
                        .weight(50)
                        .bucketStart(0)
                        .bucketEnd(4999)
                        .build();
        Variant v2 =
                Variant.builder()
                        .id(UUID.randomUUID())
                        .isControl(false)
                        .name("B")
                        .value("green")
                        .weight(50)
                        .bucketStart(5000)
                        .bucketEnd(9999)
                        .build();

        experiment = new Experiment();
        experiment.setId(experimentId);
        experiment.setFlagKey("button_color");
        experiment.setStatus(ExperimentStatus.RUNNING);
        experiment.setAudiencePercent(100);
        experiment.setSalt("test-salt");
        experiment.setPriority(0);
        experiment.setVariants(List.of(v1, v2));
    }

    @Test
    @DisplayName("Должен вернуть дефолтное значение, если активного эксперимента нет")
    void shouldReturnDefaultWhenNoExperiment() {
        when(flagRepository.findById("button_color")).thenReturn(Optional.of(flag));
        when(experimentRepository.findExperimentByFlagKeyAndStatus(anyString(), any()))
                .thenReturn(null);

        BatchDecideResponse response = decideService.decideBatch(request);

        assertNotNull(response);
        DecideResponse decideResponse = response.getDecisions().get("button_color");
        assertNotNull(decideResponse);
        assertEquals("blue", decideResponse.getValue());
    }
}
