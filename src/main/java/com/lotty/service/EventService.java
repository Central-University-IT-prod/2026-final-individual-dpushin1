package com.lotty.service;

import com.lotty.dto.EventBatchResponse;
import com.lotty.dto.EventError;
import com.lotty.dto.EventRequest;
import com.lotty.entity.Event;
import com.lotty.entity.EventType;
import com.lotty.repository.EventRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventService {
    private final EventRepository eventRepository;
    private final EventTypeService eventTypeService;
    private final TargetingService targetingService;

    private static final int MAX_DELAY_DAYS = 7;
    private static final int CLOCK_SKEW_SECONDS = 60;

    public EventBatchResponse processBatch(List<EventRequest> requests) {
        log.debug("Обработка батча из {} событий", requests.size());
        int rejected = 0;
        int duplicates = 0;
        List<EventError> errorDetails = new ArrayList<>();

        Set<UUID> incomingIdempotencyKeys =
                requests.stream().map(EventRequest::getEventId).collect(Collectors.toSet());
        Set<UUID> alreadyExistingKeys =
                eventRepository.findAllIdempotencyKeysByList(incomingIdempotencyKeys);

        List<Event> readyToInsert = new ArrayList<>(requests.size());
        Instant now = Instant.now();
        Instant limit = now.minus(MAX_DELAY_DAYS, ChronoUnit.DAYS);
        Instant futureLimit = now.plusSeconds(CLOCK_SKEW_SECONDS);

        for (EventRequest req : requests) {
            if (alreadyExistingKeys.contains(req.getEventId())) {
                duplicates++;
                continue;
            }
            UUID decisionId = req.getDecisionId();
            EventType eventType = eventTypeService.getCachedType(req.getType());
            if (eventType == null) {
                rejected++;
                errorDetails.add(
                        new EventError(
                                req.getEventId(), "Неизвестный тип эвента: " + req.getType()));
                continue;
            }
            if (!eventType.isActive()) {
                rejected++;
                errorDetails.add(
                        new EventError(
                                req.getEventId(), "Тип эвента архивирован: " + req.getType()));
                continue;
            }
            Optional<String> schemaError =
                    validateProperties(req.getProperties(), eventType.getFieldSchema());

            if (schemaError.isPresent()) {
                rejected++;
                errorDetails.add(new EventError(req.getEventId(), schemaError.get()));
                continue;
            }

            if (eventType.getValidationRuleDsl() != null) {
                boolean isValid =
                        targetingService.match(
                                eventType.getValidationRuleDsl(), req.getProperties());

                if (!isValid) {
                    rejected++;
                    errorDetails.add(
                            new EventError(
                                    req.getEventId(),
                                    "Нарушено правило бизнес-валидации: "
                                            + eventType.getValidationRuleDsl()));
                    continue;
                }
            }

            if (req.getTimestamp().isBefore(limit) || req.getTimestamp().isAfter(futureLimit)) {
                rejected++;
                log.warn("Событие отклонено - недопустимое время: {}", req.getTimestamp());
                errorDetails.add(new EventError(req.getEventId(), "Недопустимое время события"));
                continue;
            }

            readyToInsert.add(
                    Event.builder()
                            .idempotencyKey(req.getEventId())
                            .decisionId(decisionId)
                            .type(req.getType())
                            .eventTimestamp(req.getTimestamp())
                            .properties(req.getProperties())
                            .build());
        }
        int accepted = 0;

        if (!readyToInsert.isEmpty()) {
            accepted = eventRepository.saveBatchNative(readyToInsert);

            // Защита от редких случаев, когда между проверкой наличия и вставкой появляется
            // дубликат (например, при параллельной обработке, гонка)
            int dbDuplicates = readyToInsert.size() - accepted;
            duplicates += dbDuplicates;
        }

        EventBatchResponse response =
                EventBatchResponse.builder()
                        .accepted(accepted)
                        .duplicates(duplicates)
                        .rejected(rejected)
                        .errors(errorDetails)
                        .build();

        log.debug(
                "Результат обработки батча: принято={}, дубликатов={}, отклонено={}",
                accepted,
                duplicates,
                rejected);
        return response;
    }

    // empty - если всё ок, иначе описание ошибки
    private Optional<String> validateProperties(
            Map<String, Object> props, Map<String, String> schema) {
        if (schema == null || schema.isEmpty()) {
            return Optional.empty();
        }

        if (props == null) {
            return Optional.of(
                    "Отсутствуют свойства (properties) для типа события, который требует их наличия");
        }

        // 1. Проверка наличия обязательных полей
        List<String> missingFields =
                schema.keySet().stream().filter(key -> !props.containsKey(key)).toList();

        if (!missingFields.isEmpty()) {
            return Optional.of(
                    "Отсутствуют обязательные поля: " + String.join(", ", missingFields));
        }

        // 2. Проверка типов значений
        for (Map.Entry<String, String> schemaEntry : schema.entrySet()) {
            String fieldName = schemaEntry.getKey();
            String expectedType = schemaEntry.getValue().toLowerCase();
            Object actualValue = props.get(fieldName);

            if (actualValue == null) {
                return Optional.of("Поле '" + fieldName + "' не может быть null");
            }

            // todo проблема будет если "amount": "100". если останется время - пофиксить
            boolean typeMismatch =
                    switch (expectedType) {
                        case "number" -> !(actualValue instanceof Number);
                        case "string" -> !(actualValue instanceof String);
                        case "boolean" -> !(actualValue instanceof Boolean);
                        default ->
                                false; // todo мб кидать ошибку + types может надо перевести на enum
                    };

            if (typeMismatch) {
                return Optional.of(
                        String.format("Поле '%s' должно быть типа %s", fieldName, expectedType));
            }
        }

        return Optional.empty();
    }
}
