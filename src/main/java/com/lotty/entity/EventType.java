package com.lotty.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "event_types")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventType {
    @Id
    @Column(nullable = false)
    private String key;

    private String name;
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    // Если true — это событие используется для расчета конверсии только при взаимодействии
    // пользователя с экспериментом!
    // (он реально увидел кнопку/нажал на нее и тд)
    @Column(nullable = false)
    @Builder.Default
    private boolean requiresExposure = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, String> fieldSchema;

    @Column(columnDefinition = "TEXT")
    private String validationRuleDsl;
}
