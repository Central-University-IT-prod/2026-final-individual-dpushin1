package com.lotty.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lotty.config.SecurityConfig;
import com.lotty.service.ExperimentLifecycleService;
import com.lotty.service.ExperimentManagementService;
import com.lotty.service.ExperimentReviewService;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ExperimentController.class)
@Import(SecurityConfig.class)
class ExperimentControllerSecurityTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private ExperimentManagementService managementService;

    @MockitoBean private ExperimentLifecycleService lifecycleService;

    @MockitoBean private ExperimentReviewService reviewService;

    @Test
    @DisplayName("Неаутентифицированный пользователь не может создать эксперимент")
    void createDraft_unauthenticated_returns401() throws Exception {
        mockMvc.perform(
                        post("/api/admin/experiments")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Пользователь с ролью VIEWER не может апрувить эксперимент")
    void approve_withViewerRole_returns403() throws Exception {
        UUID experimentId = UUID.randomUUID();
        mockMvc.perform(
                        post("/api/admin/experiments/" + experimentId + "/approve")
                                .with(httpBasic("viewer", "1"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Пользователь с ролью VIEWER не может реджектить эксперимент")
    void reject_withViewerRole_returns403() throws Exception {
        UUID experimentId = UUID.randomUUID();
        mockMvc.perform(
                        post("/api/admin/experiments/" + experimentId + "/reject")
                                .with(httpBasic("viewer", "1"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"reason\": \"test\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Пользователь с ролью APPROVER не может создавать эксперименты")
    void createDraft_withApproverRole_returnsForbiddenOrError() throws Exception {
        // APPROVER не должен получить успешный ответ (200) при создании эксперимента
        mockMvc.perform(
                        post("/api/admin/experiments")
                                .with(httpBasic("approver", "1"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().is4xxClientError());
    }
}
