package com.strive.app.services.impl;

import com.strive.app.domain.entities.CatalogFoodEntity;
import com.strive.app.domain.entities.FoodEntity;
import com.strive.app.repositories.CatalogFoodRepository;
import com.strive.app.repositories.FoodRepository;
import com.strive.app.search.Barcodes;
import com.strive.app.services.FoodsService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.hibernate.search.mapper.orm.Search;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FoodsServiceImpl implements FoodsService {

    private static final int MAX_RESULTS = 25;

    private final FoodRepository foodRepository;
    private final CatalogFoodRepository catalogFoodRepository;
    private final EntityManager entityManager;

    @Override
    public List<FoodEntity> findAllByUserCreatedBy_Id(UUID userId) {
        return foodRepository.findAllByUserCreatedBy_Id(userId);
    }

    @Override
    public FoodEntity findById(UUID foodId) {
        return foodRepository.findById(foodId).orElseThrow();
    }

    @Override
    public List<FoodEntity> getRecentFoods(UUID userId) {
        return foodRepository.findAllByInUserRecents_Id(userId);
    }

    @Override
    public FoodEntity save(FoodEntity foodEntity) {
        if (foodEntity.getId() == null) {
            return foodRepository.save(foodEntity);
        }

        // Updating an existing entity
        return foodRepository.findById(foodEntity.getId())
                .map(existing -> {
                    if (foodEntity.getFoodName() != null) existing.setFoodName(foodEntity.getFoodName());
                    if (foodEntity.getFoodBrandName() != null) existing.setFoodBrandName(foodEntity.getFoodBrandName());
                    if (foodEntity.getFoodBrandOwner() != null) existing.setFoodBrandOwner(foodEntity.getFoodBrandOwner());

                    if (foodEntity.getCalories() != null) existing.setCalories(foodEntity.getCalories());
                    if (foodEntity.getProtein() != null) existing.setProtein(foodEntity.getProtein());
                    if (foodEntity.getCarbohydrates() != null) existing.setCarbohydrates(foodEntity.getCarbohydrates());
                    if (foodEntity.getFat() != null) existing.setFat(foodEntity.getFat());
                    if (foodEntity.getFiber() != null) existing.setFiber(foodEntity.getFiber());
                    if (foodEntity.getSugar() != null) existing.setSugar(foodEntity.getSugar());
                    if (foodEntity.getSaturatedFat() != null) existing.setSaturatedFat(foodEntity.getSaturatedFat());
                    if (foodEntity.getPolyunsaturatedFat() != null) existing.setPolyunsaturatedFat(foodEntity.getPolyunsaturatedFat());
                    if (foodEntity.getMonounsaturatedFat() != null) existing.setMonounsaturatedFat(foodEntity.getMonounsaturatedFat());
                    if (foodEntity.getTransFat() != null) existing.setTransFat(foodEntity.getTransFat());
                    if (foodEntity.getCholesterol() != null) existing.setCholesterol(foodEntity.getCholesterol());
                    if (foodEntity.getSodium() != null) existing.setSodium(foodEntity.getSodium());
                    if (foodEntity.getPotassium() != null) existing.setPotassium(foodEntity.getPotassium());

                    if (foodEntity.getServingSize() != null) existing.setServingSize(foodEntity.getServingSize());
                    if (foodEntity.getServingUnit() != null) existing.setServingUnit(foodEntity.getServingUnit());
                    if (foodEntity.getHouseholdServingText() != null) existing.setHouseholdServingText(foodEntity.getHouseholdServingText());

                    // relations
                    if (foodEntity.getUserCreatedBy() != null) existing.setUserCreatedBy(foodEntity.getUserCreatedBy());
                    if (foodEntity.getMealConnectedTo() != null) existing.setMealConnectedTo(foodEntity.getMealConnectedTo());

                    return foodRepository.save(existing);
                })
                .orElseThrow(() -> new EntityNotFoundException("Food not found with id " + foodEntity.getId()));
    }

    @Override
    public void delete(FoodEntity foodEntity) {
        foodRepository.delete(foodEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FoodEntity> search(String query) {
        return Search.session(entityManager).search(CatalogFoodEntity.class)
                .where(f -> f.match()
                        .field("name").boost(3f)
                        .fields("brandName", "brandOwner")
                        .matching(query)
                        .fuzzy(1, 2)) // one typo per word, after the first two letters
                .fetchHits(MAX_RESULTS)
                .stream().map(this::toFoodEntity).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FoodEntity> findByBarcode(String barcode) {
        return Barcodes.candidates(barcode).stream()
                .flatMap(candidate -> catalogFoodRepository.findByBarcodes(candidate).stream())
                .findFirst()
                .map(this::toFoodEntity);
    }

    // The id stays empty because save() treats a food with an id as an existing user food
    private FoodEntity toFoodEntity(CatalogFoodEntity food) {
        return FoodEntity.builder()
                .foodName(food.getName())
                .foodBrandName(food.getBrandName())
                .foodBrandOwner(food.getBrandOwner())
                .calories(perGram(food.getCalories()))
                .protein(perGram(food.getProteinG()))
                .carbohydrates(perGram(food.getCarbohydratesG()))
                .fat(perGram(food.getFatG()))
                .fiber(perGram(food.getFiberG()))
                .sugar(perGram(food.getSugarG()))
                .saturatedFat(perGram(food.getSaturatedFatG()))
                .polyunsaturatedFat(perGram(food.getPolyunsaturatedFatG()))
                .monounsaturatedFat(perGram(food.getMonounsaturatedFatG()))
                .transFat(perGram(food.getTransFatG()))
                .cholesterol(perGram(food.getCholesterolMg()))
                .sodium(perGram(food.getSodiumMg()))
                .potassium(perGram(food.getPotassiumMg()))
                .servingSize(food.getServingSize())
                .servingUnit(food.getBaseUnit())
                .householdServingText(food.getServingText())
                .build();
    }

    // The catalog stores nutrients per 100 g or ml, but the app expects them per 1
    private Double perGram(Double per100) {
        return per100 == null ? null : per100 / 100;
    }
}
