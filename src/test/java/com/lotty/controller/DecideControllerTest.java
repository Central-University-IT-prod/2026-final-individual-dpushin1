package com.lotty.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.lotty.config.SecurityConfig;
import com.lotty.dto.BatchDecideResponse;
import com.lotty.dto.DecideResponse;
import com.lotty.exception.ResourceNotFoundException;
import com.lotty.service.DecideService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DecideController.class)
@Import({SecurityConfig.class, DecideControllerTest.TestConfig.class})
class DecideControllerTest {

    @TestConfiguration
    static class TestConfig {
        @Bean
        public MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }
    }

    @Autowired private MockMvc mockMvc;

    @MockitoBean private DecideService decideService;

    @Test
    @DisplayName("Негативный тест: запрос Decide с пустым списком флагов возвращает 422")
    void decide_withEmptyFlagKeys_returns422() throws Exception {
        mockMvc.perform(
                        post("/api/decide")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                    "flagKeys": [],
                                    "entityId": "user-123"
                                }
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Негативный тест: запрос Decide без entityId возвращает ошибку")
    void decide_withoutEntityId_returnsError() throws Exception {
        mockMvc.perform(
                        post("/api/decide")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                    "flagKeys": ["some-flag"]
                                }
                                """))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("Негативный тест: запрос Decide с несуществующим флагом возвращает ошибку сервиса")
    void decide_withNonExistentFlag_returnsError() throws Exception {
        when(decideService.decideBatch(any()))
                .thenThrow(new ResourceNotFoundException("Флаг не найден: non-existent-flag"));

        mockMvc.perform(
                        post("/api/decide")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                    "flagKeys": ["non-existent-flag"],
                                    "entityId": "user-123"
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Позитивный тест: корректный запрос Decide возвращает 200")
    void decide_withValidRequest_returns200() throws Exception {
        UUID decisionId = UUID.randomUUID();
        BatchDecideResponse response =
                new BatchDecideResponse(
                        Map.of(
                                "test-flag",
                                new DecideResponse("value-a", decisionId, null, null, null)));
        when(decideService.decideBatch(any())).thenReturn(response);

        mockMvc.perform(
                        post("/api/decide")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                    "flagKeys": ["test-flag"],
                                    "entityId": "user-123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decisions.test-flag.value").value("value-a"));
    }

    @Test
    @DisplayName("Негативный тест: запрос Decide с невалидным JSON возвращает 400")
    void decide_withInvalidJson_returns400() throws Exception {
        mockMvc.perform(
                        post("/api/decide")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{invalid json}"))
                .andExpect(status().isBadRequest());
    }
}
