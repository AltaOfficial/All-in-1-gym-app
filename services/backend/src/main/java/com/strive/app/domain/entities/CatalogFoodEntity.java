package com.strive.app.domain.entities;

import com.strive.app.enums.CatalogSource;
import com.strive.app.search.FoodAnalysisConfigurer;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.FullTextField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.Indexed;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Indexed
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "catalog_foods",
        uniqueConstraints = @UniqueConstraint(columnNames = {"source", "source_id"}))
public class CatalogFoodEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CatalogSource source;
    @Column(nullable = false)
    private String sourceId;
    private Instant sourceUpdatedAt;
    @Column(nullable = false)
    private Instant importedAt;

    @ElementCollection
    @CollectionTable(name = "catalog_food_barcodes",
            joinColumns = @JoinColumn(name = "food_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = "barcode"),
            indexes = @Index(columnList = "food_id"))
    @Column(name = "barcode", length = 14, nullable = false)
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Set<String> barcodes = new HashSet<>();

    // "text" because the default column stops at 255 characters
    @FullTextField(analyzer = FoodAnalysisConfigurer.FOOD)
    @Column(nullable = false, columnDefinition = "text")
    private String name;
    @FullTextField(analyzer = FoodAnalysisConfigurer.FOOD)
    @Column(columnDefinition = "text")
    private String brandName;
    @FullTextField(analyzer = FoodAnalysisConfigurer.FOOD)
    @Column(columnDefinition = "text")
    private String brandOwner;
    @Column(columnDefinition = "text")
    private String category;
    private Integer popularity;

    @Column(nullable = false)
    private String baseUnit; // "g" or "ml"; "g" when unknown
    private Double servingSize;
    @Column(columnDefinition = "text")
    private String servingText;

    // nutrients are per 100 g or 100 ml; null means unknown
    // names are explicit because the default naming would give "proteing", not "protein_g"
    private Double calories;
    @Column(name = "protein_g")
    private Double proteinG;
    @Column(name = "carbohydrates_g")
    private Double carbohydratesG;
    @Column(name = "fat_g")
    private Double fatG;
    @Column(name = "fiber_g")
    private Double fiberG;
    @Column(name = "sugar_g")
    private Double sugarG;
    @Column(name = "saturated_fat_g")
    private Double saturatedFatG;
    @Column(name = "polyunsaturated_fat_g")
    private Double polyunsaturatedFatG;
    @Column(name = "monounsaturated_fat_g")
    private Double monounsaturatedFatG;
    @Column(name = "trans_fat_g")
    private Double transFatG;
    private Double cholesterolMg;
    private Double sodiumMg;
    private Double potassiumMg;
}
