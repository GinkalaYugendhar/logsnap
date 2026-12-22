package com.gy.logsnap.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.metamodel.EntityType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves that the Flyway migration and the JPA entities agree on table and column names.
 * Selecting one page from every repository makes Hibernate emit {@code select <every mapped column> from <table>},
 * so a missing/renamed column or table fails here even though all tables are empty.
 * (Type-level agreement is checked against a real MySQL by {@link MySqlCompatibilityIT}.)
 */
@SpringBootTest
@ActiveProfiles("test")
class SchemaMappingTest {

    @Autowired
    private Map<String, JpaRepository<?, ?>> repositories;
    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("every repository can read its table with all mapped columns")
    void everyRepositoryQueriesItsTable() {
        assertThat(repositories).isNotEmpty();
        repositories.forEach((name, repository) -> {
            try {
                repository.findAll(PageRequest.of(0, 1));
            } catch (RuntimeException e) {
                throw new AssertionError("Repository '" + name + "' cannot query its table: " + e.getMessage(), e);
            }
        });
    }

    @Test
    @DisplayName("every JPA entity is served by a repository (so the check above covers the whole schema)")
    void everyEntityHasARepository() {
        Set<String> entityNames = new HashSet<>();
        for (EntityType<?> type : entityManager.getMetamodel().getEntities()) {
            entityNames.add(type.getName());
        }
        // repository bean names are "<entityName>Repository" with a lower-case first letter
        Set<String> covered = new HashSet<>();
        repositories.keySet().forEach(name -> covered.add(
                Character.toUpperCase(name.charAt(0)) + name.substring(1).replace("Repository", "")));
        assertThat(covered).containsAll(entityNames);
    }
}
