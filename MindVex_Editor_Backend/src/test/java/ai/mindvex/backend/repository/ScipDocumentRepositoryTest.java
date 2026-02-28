package ai.mindvex.backend.repository;

import ai.mindvex.backend.entity.ScipDocument;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.BeforeEach;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("ScipDocumentRepository Slice Tests")
class ScipDocumentRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ScipDocumentRepository repository;

    @BeforeEach
    void setUp() {
        entityManager.getEntityManager().createNativeQuery("CREATE SCHEMA IF NOT EXISTS code_intelligence")
                .executeUpdate();
        System.out.println("AVAILABLE SCHEMAS: "
                + entityManager.getEntityManager().createNativeQuery("SHOW SCHEMAS").getResultList());
    }

    @Test
    @DisplayName("findByUserIdAndRepoUrlAndRelativeUri identifies correct document")
    void testFindByCoordinates() {
        ScipDocument doc = new ScipDocument();
        doc.setUserId(2L);
        doc.setRepoUrl("http://scip.repo");
        doc.setRelativeUri("src/Main.java");
        doc.setLanguage("java");
        entityManager.persistAndFlush(doc);

        Optional<ScipDocument> found = repository.findByUserIdAndRepoUrlAndRelativeUri(2L, "http://scip.repo",
                "src/Main.java");

        assertThat(found).isPresent();
        assertThat(found.get().getLanguage()).isEqualTo("java");
    }
}
