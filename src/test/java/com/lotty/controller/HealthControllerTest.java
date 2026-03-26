package com.lotty.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lotty.config.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.LivenessState;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
@Import(SecurityConfig.class)
class HealthControllerTest {
    @Autowired private MockMvc mockMvc;

    @MockitoBean private ApplicationAvailability availability;

    @Test
    @DisplayName("Health endpoint возвращает ALIVE при нормальной работе")
    void health_returns200() throws Exception {
        when(availability.getLivenessState()).thenReturn(LivenessState.CORRECT);

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("ALIVE"));
    }

    @Test
    @DisplayName("Ready endpoint возвращает READY при нормальной работе")
    void ready_returns200() throws Exception {
        when(availability.getReadinessState()).thenReturn(ReadinessState.ACCEPTING_TRAFFIC);

        mockMvc.perform(get("/ready"))
                .andExpect(status().isOk())
                .andExpect(content().string("READY"));
    }
}
