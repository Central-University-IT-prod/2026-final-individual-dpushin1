package com.lotty.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

import com.lotty.dto.EventBatchResponse;
import com.lotty.dto.EventRequest;
import com.lotty.entity.EventType;
import com.lotty.repository.EventRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock private EventRepository eventRepository;
    @Mock private EventTypeService eventTypeService;
    @Mock private TargetingService targetingService;

    @InjectMocks private EventService eventService;

    private UUID validDecisionId;

    @BeforeEach
    void setUp() {
        validDecisionId = UUID.randomUUID();
        lenient()
                .when(eventRepository.findAllIdempotencyKeysByList(any()))
                .thenReturn(new HashSet<>());
    }

    @Test
    @DisplayName("Успешная обработка пачки событий")
    void shouldProcessBatchSuccessfully() {
        Instant now = Instant.now();
        EventRequest req1 = createRequest(UUID.randomUUID(), validDecisionId, "page_view", now);

        EventType eventType = new EventType();
        eventType.setActive(true);
        eventType.setName("page_view");

        when(eventTypeService.getCachedType("page_view")).thenReturn(eventType);
        when(eventRepository.saveBatchNative(anyList())).thenReturn(1);

        EventBatchResponse response = eventService.processBatch(List.of(req1));

        assertEquals(1, response.getAccepted());
        assertEquals(0, response.getRejected());
    }

    @Test
    @DisplayName("Отклонение события с неизвестным типом")
    void shouldRejectUnknownEventType() {
        EventRequest req =
                createRequest(UUID.randomUUID(), validDecisionId, "unknown_type", Instant.now());

        when(eventTypeService.getCachedType("unknown_type")).thenReturn(null);

        EventBatchResponse response = eventService.processBatch(List.of(req));

        assertEquals(0, response.getAccepted());
        assertEquals(1, response.getRejected());
        assertTrue(response.getErrors().get(0).getReason().contains("Неизвестный тип"));
    }

    @Test
    @DisplayName("Отклонение события из будущего")
    void shouldRejectFutureEvent() {
        Instant future = Instant.now().plus(1, ChronoUnit.HOURS);
        EventRequest req = createRequest(UUID.randomUUID(), validDecisionId, "page_view", future);

        EventType eventType = new EventType();
        eventType.setActive(true);
        eventType.setName("page_view");

        when(eventTypeService.getCachedType("page_view")).thenReturn(eventType);

        EventBatchResponse response = eventService.processBatch(List.of(req));

        assertEquals(1, response.getRejected());
        assertTrue(response.getErrors().get(0).getReason().contains("время события"));
    }

    private EventRequest createRequest(UUID eventId, UUID decisionId, String type, Instant ts) {
        EventRequest req = new EventRequest();
        req.setEventId(eventId);
        req.setDecisionId(decisionId);
        req.setType(type);
        req.setTimestamp(ts);
        return req;
    }
}
