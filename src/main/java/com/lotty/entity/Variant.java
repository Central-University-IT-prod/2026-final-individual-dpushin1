package com.lotty.entity;

import com.github.f4b6a3.uuid.UuidCreator;
import jakarta.persistence.*;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "variants")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Variant {
    @Id @Builder.Default private UUID id = UuidCreator.getTimeOrderedEpoch();

    @Column(nullable = false)
    @Builder.Default
    private boolean isControl = false;

    private String name;
    private String value;
    private Integer weight;

    // чтобы потом не переводить в проценты
    private Integer bucketStart;
    private Integer bucketEnd;
}
