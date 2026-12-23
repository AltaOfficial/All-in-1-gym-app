package com.strive.app.repositories;

import com.strive.app.domain.entities.CatalogFoodEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CatalogFoodRepository extends JpaRepository<CatalogFoodEntity, UUID> {
    Optional<CatalogFoodEntity> findByBarcodes(String barcode);
}
