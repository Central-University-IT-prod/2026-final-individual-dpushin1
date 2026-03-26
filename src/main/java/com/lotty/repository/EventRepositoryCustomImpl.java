package com.lotty.repository;

import com.lotty.entity.Event;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

@Repository
@RequiredArgsConstructor
@Slf4j
public class EventRepositoryCustomImpl implements EventRepositoryCustom {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    // todo тестировать надо бы
    @Override
    public int saveBatchNative(List<Event> events) {
        if (events.isEmpty()) return 0;

        String sql =
                """
            INSERT INTO events (id, decision_id, idempotency_key, type, event_timestamp, received_at, properties)
            VALUES (?, ?, ?, ?, ?, ?, ?::jsonb)
            ON CONFLICT (idempotency_key) DO NOTHING
            """;

        int[] results =
                jdbcTemplate.batchUpdate(
                        sql,
                        new BatchPreparedStatementSetter() {
                            @Override
                            public void setValues(PreparedStatement ps, int i) throws SQLException {
                                Event event = events.get(i);
                                ps.setObject(1, event.getId());
                                ps.setObject(2, event.getDecisionId());
                                ps.setObject(3, event.getIdempotencyKey());
                                ps.setString(4, event.getType());
                                ps.setTimestamp(5, Timestamp.from(event.getEventTimestamp()));
                                ps.setTimestamp(6, Timestamp.from(Instant.now()));

                                try {
                                    if (event.getProperties() != null
                                            && !event.getProperties().isEmpty()) {
                                        String json =
                                                objectMapper.writeValueAsString(
                                                        event.getProperties());
                                        ps.setString(7, json);
                                    } else {
                                        ps.setNull(7, Types.OTHER);
                                    }
                                } catch (Exception e) {
                                    log.error(
                                            "Критическая ошибка сериализации свойств события {}",
                                            event.getIdempotencyKey());
                                    throw new RuntimeException(
                                            "Ошибка сериализации properties в JSON", e);
                                }
                            }

                            @Override
                            public int getBatchSize() {
                                return events.size();
                            }
                        });

        int accepted = 0;
        for (int res : results) {
            if (res > 0 || res == -2) accepted++;
        }
        return accepted;
    }
}
