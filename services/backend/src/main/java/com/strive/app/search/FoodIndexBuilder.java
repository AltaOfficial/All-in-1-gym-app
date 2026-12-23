package com.strive.app.search;

import com.strive.app.domain.entities.CatalogFoodEntity;
import com.strive.app.repositories.CatalogFoodRepository;
import jakarta.persistence.EntityManagerFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.search.mapper.orm.Search;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Builds the food search index from the catalog_foods table. Name search finds nothing until this has run.
 * Runs at startup when the index was never fully built. After importing new foods, start once with
 * app.rebuild-food-index=true (REBUILD_FOOD_INDEX) to build it again.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FoodIndexBuilder implements ApplicationRunner {

    private final EntityManagerFactory entityManagerFactory;
    private final CatalogFoodRepository catalogFoodRepository;

    @Value("${app.rebuild-food-index}")
    private boolean rebuild;

    @Value("${spring.jpa.properties.hibernate.search.backend.directory.root}")
    private Path indexFolder;

    @Override
    public void run(ApplicationArguments args) {
        // Written only after a full build, so an interrupted build starts over next time
        Path finished = indexFolder.resolve("build-finished");
        if (!rebuild && Files.exists(finished)) {
            return;
        }
        try {
            if (catalogFoodRepository.count() == 0) {
                log.warn("The food catalog is empty, so there is no search index to build");
                return;
            }
            log.info("Building the food search index. This can take a few minutes");
            Files.deleteIfExists(finished);
            Search.mapping(entityManagerFactory).scope(CatalogFoodEntity.class).massIndexer()
                    .batchSizeToLoadObjects(500)
                    .startAndWait();
            Files.createDirectories(indexFolder);
            Files.createFile(finished);
            log.info("Food search index is ready");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException e) {
            // The rest of the app works without food search, so do not stop it
            log.error("Could not build the food search index", e);
        }
    }
}
