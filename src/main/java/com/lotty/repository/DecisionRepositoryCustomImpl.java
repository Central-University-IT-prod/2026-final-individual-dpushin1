package com.lotty.repository;

import com.lotty.entity.Decision;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DecisionRepositoryCustomImpl implements DecisionRepositoryCustom {
    private final JdbcTemplate jdbcTemplate;

    @Override
    public int saveBatchNative(List<Decision> decisions) {
        if (decisions.isEmpty()) return 0;

        String sql =
                """
            INSERT INTO decisions (id, flag_key, experiment_id, variant_id, entity_id, exclusion_reason, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO NOTHING
            """;

        int[] results =
                jdbcTemplate.batchUpdate(
                        sql,
                        new BatchPreparedStatementSetter() {
                            @Override
                            public void setValues(PreparedStatement ps, int i) throws SQLException {
                                Decision d = decisions.get(i);
                                ps.setObject(1, d.getId());
                                ps.setString(2, d.getFlagKey());
                                ps.setObject(3, d.getExperimentId());
                                ps.setObject(4, d.getVariantId());
                                ps.setString(5, d.getEntityId());
                                ps.setString(6, d.getExclusionReason());
                                ps.setTimestamp(7, Timestamp.from(Instant.now()));
                            }

                            @Override
                            public int getBatchSize() {
                                return decisions.size();
                            }
                        });

        int accepted = 0;
        for (int res : results) {
            if (res > 0 || res == -2) accepted++;
        }
        return accepted;
    }
}
