package com.strive.app.search;

import com.strive.app.domain.entities.CatalogFoodEntity;
import com.strive.app.domain.entities.FoodEntity;
import com.strive.app.enums.CatalogSource;
import com.strive.app.repositories.CatalogFoodRepository;
import com.strive.app.services.impl.FoodsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Runs the real search against an in-memory database and index. */
@DataJpaTest(properties = {
        "app.rebuild-food-index=true",
        "spring.datasource.url=jdbc:h2:mem:foods",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.search.backend.directory.type=local-heap",
        "spring.jpa.properties.hibernate.search.backend.directory.root=target/test-search-index"
})
@Import({FoodsServiceImpl.class, FoodIndexBuilder.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED) // the index builder only sees committed foods
class FoodSearchTest {

    @Autowired
    private CatalogFoodRepository catalog;
    @Autowired
    private FoodsServiceImpl foods;
    @Autowired
    private FoodIndexBuilder indexBuilder;

    @BeforeEach
    void setUp() {
        catalog.deleteAll();
        catalog.saveAll(List.of(
                food("1", "Coca-Cola Can", "Coca-Cola").servingSize(355.0).baseUnit("ml").calories(39.4)
                        .servingText("1 can").barcodes(Set.of("00049000028911", "00049000028904")).build(),
                food("2", "Chicken breast, grilled", null).calories(165.0).build(),
                food("3", "Crème brûlée", "Dessert Co").build(),
                food("4", "Eggs, whole, raw", null).build(),
                food("5", "Crackers", "Chicken Farm").build()));
        indexBuilder.run(null);
    }

    private static CatalogFoodEntity.CatalogFoodEntityBuilder food(String id, String name, String brand) {
        return CatalogFoodEntity.builder().source(CatalogSource.OFF).sourceId(id).importedAt(Instant.now())
                .baseUnit("g").name(name).brandName(brand);
    }

    private List<String> search(String query) {
        return foods.search(query).stream().map(FoodEntity::getFoodName).toList();
    }

    @Test
    void ranksNameMatchesAboveBrandMatches() {
        assertThat(search("chicken")).containsExactly("Chicken breast, grilled", "Crackers");
    }

    @Test
    void forgivesTyposAccentsAndPlurals() {
        assertThat(search("chiken brest")).first().isEqualTo("Chicken breast, grilled");
        assertThat(search("creme brulee")).containsExactly("Crème brûlée");
        assertThat(search("egg")).containsExactly("Eggs, whole, raw");
    }

    @Test
    void findsNothingForBlankOrUnknownText() {
        assertThat(search(" ")).isEmpty();
        assertThat(search("zzzzzz")).isEmpty();
    }

    @Test
    void findsOneFoodByAnyOfItsBarcodes() {
        for (String code : List.of("049000028911", "0049000028904")) {
            FoodEntity food = foods.findByBarcode(code).orElseThrow();
            assertThat(food.getFoodName()).isEqualTo("Coca-Cola Can");
            assertThat(food.getId()).isNull();
            assertThat(food.getCalories()).isCloseTo(0.394, within(1e-9));
            assertThat(food.getProtein()).isNull();
            assertThat(food.getServingSize()).isEqualTo(355.0);
            assertThat(food.getServingUnit()).isEqualTo("ml");
            assertThat(food.getHouseholdServingText()).isEqualTo("1 can");
        }
        assertThat(foods.findByBarcode("012345678905")).isEmpty();
    }
}
