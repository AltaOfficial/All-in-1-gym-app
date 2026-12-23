package com.strive.app.domain.entities;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "catalog_food_portions", indexes = @Index(columnList = "food_id"))
public class CatalogFoodPortionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "food_id", nullable = false)
    @ToString.Exclude
    private CatalogFoodEntity food;

    @Column(nullable = false, columnDefinition = "text")
    private String label;
    @Column(nullable = false)
    private Double gramWeight;
    @Column(nullable = false)
    private Integer sortOrder; // 0 when unknown
}
