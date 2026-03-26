package com.lotty.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@Slf4j
@Profile("!test")
public class DatabaseIndexConfig {
    @Bean
    public ApplicationRunner initializeIndexes(JdbcTemplate jdbcTemplate) {
        return args -> {
            log.info(
                    "Создание уникального индекса для единственности активного эксперимента на флаг");
            jdbcTemplate.execute(
                    """
                CREATE UNIQUE INDEX IF NOT EXISTS idx_single_active_experiment
                ON experiments (flag_key)
                WHERE status IN ('RUNNING', 'PAUSED')
                """);
        };
    }
}
