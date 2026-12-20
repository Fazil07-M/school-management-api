package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "Cache", description = "Hibernate keş statistikasının idarə olunması")
@RestController
@RequestMapping("/api/cache")
public class CacheController {

    private final Statistics statistics;

    public CacheController(EntityManagerFactory entityManagerFactory) {
        this.statistics = entityManagerFactory
                .unwrap(SessionFactory.class)
                .getStatistics();
    }

    // Hibernate keş statistikasını qaytarır.
    @Operation(summary = "Keş statistikasını gətir", description = "Second-level və query keş üzrə hit/miss/put göstəricilərini qaytarır")
    @GetMapping("/stats")
    public Map<String, Object> getCacheStats() {
        return Map.of(
                "secondLevelCacheHitCount", statistics.getSecondLevelCacheHitCount(),
                "secondLevelCacheMissCount", statistics.getSecondLevelCacheMissCount(),
                "secondLevelCachePutCount", statistics.getSecondLevelCachePutCount(),
                "queryCacheHitCount", statistics.getQueryCacheHitCount(),
                "queryCacheMissCount", statistics.getQueryCacheMissCount()
        );
    }

    // Hibernate keş statistikasını təmizləyir.
    @Operation(summary = "Keş statistikasını təmizlə", description = "Hibernate keş statistikasının sayğaclarını sıfırlayır")
    @DeleteMapping("/stats")
    public Map<String, String> clearStats() {
        statistics.clear();
        return Map.of("message", "Hibernate statistics cleared");
    }
}