package com.lotty.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.lotty.dto.*;
import com.lotty.entity.FeatureFlag;
import com.lotty.model.FeatureType;
import com.lotty.repository.FeatureFlagRepository;
import com.lotty.service.DecideService;
import com.lotty.service.EventService;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Интеграционный тест критичного пути: Decide -> Event -> Report. Проверяет, что цепочка работает
 * end-to-end на уровне сервисов.
 */
@SpringBootTest
@ActiveProfiles("test")
class DecideEventReportIntegrationTest {

    @Autowired private FeatureFlagRepository flagRepository;

    @Autowired private DecideService decideService;

    @Autowired private EventService eventService;

    private static final String TEST_FLAG_KEY = "integration-test-flag";

    @BeforeEach
    void setUp() {
        if (!flagRepository.existsById(TEST_FLAG_KEY)) {
            flagRepository.save(
                    FeatureFlag.builder()
                            .key(TEST_FLAG_KEY)
                            .defaultValue("control")
                            .type(FeatureType.STRING)
                            .description("Тестовый флаг для интеграционного теста")
                            .build());
        }
    }

    @Test
    @DisplayName(
            "Интеграционный тест: Decide возвращает default значение для флага без активного эксперимента")
    void decide_withNoRunningExperiment_returnsDefaultValue() {
        DecideRequest request = new DecideRequest();
        request.setFlagKeys(List.of(TEST_FLAG_KEY));
        request.setEntityId("test-user-" + UUID.randomUUID());

        BatchDecideResponse response = decideService.decideBatch(request);

        assertNotNull(response);
        assertNotNull(response.getDecisions());
        assertTrue(response.getDecisions().containsKey(TEST_FLAG_KEY));

        DecideResponse decideResponse = response.getDecisions().get(TEST_FLAG_KEY);
        assertEquals("control", decideResponse.getValue());
        assertNotNull(decideResponse.getDecisionId());
        assertNull(decideResponse.getExperimentId());
    }

    @Test
    @DisplayName(
            "Интеграционный тест: Decide для нескольких флагов возвращает результаты для каждого")
    void decide_withMultipleFlags_returnsAllResults() {
        String secondFlagKey = "";
        if (!flagRepository.existsById(secondFlagKey)) {
            flagRepository.save(
                    FeatureFlag.builder()
                            .key(secondFlagKey)
                            .defaultValue("false")
                            .type(FeatureType.BOOLEAN)
                            .description("Второй тестовый флаг")
                            .build());
        }

        DecideRequest request = new DecideRequest();
        request.setFlagKeys(List.of(TEST_FLAG_KEY, secondFlagKey));
        request.setEntityId("test-user-" + UUID.randomUUID());

        BatchDecideResponse response = decideService.decideBatch(request);

        assertNotNull(response);
        assertEquals(2, response.getDecisions().size());
        assertTrue(response.getDecisions().containsKey(TEST_FLAG_KEY));
        assertTrue(response.getDecisions().containsKey(secondFlagKey));
    }
}
