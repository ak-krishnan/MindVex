package ai.mindvex.backend.repository;

import ai.mindvex.backend.entity.ScipOccurrence;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.BeforeEach;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("ScipOccurrenceRepository Slice Tests")
class ScipOccurrenceRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ScipOccurrenceRepository repository;

    @BeforeEach
    void setUp() {
        entityManager.getEntityManager().createNativeQuery("CREATE SCHEMA IF NOT EXISTS code_intelligence")
                .executeUpdate();
    }

    @Test
    @DisplayName("findAtPosition locates the narrowest targeted cursor bounding box")
    void testFindAtPosition() {
        ScipOccurrence parent = new ScipOccurrence();
        parent.setDocumentId(10L);
        parent.setSymbol("ParentSymbol");
        parent.setStartLine(5);
        parent.setStartChar(0);
        parent.setEndLine(10);
        parent.setEndChar(20);
        entityManager.persist(parent);

        ScipOccurrence child = new ScipOccurrence();
        child.setDocumentId(10L);
        child.setSymbol("ChildSymbol");
        child.setStartLine(5);
        child.setStartChar(5);
        child.setEndLine(5);
        child.setEndChar(15);
        entityManager.persist(child);

        entityManager.flush();

        List<ScipOccurrence> found = repository.findAtPosition(10L, 5, 10);

        assertThat(found).hasSize(2);
        // The most specific (smallest box) comes first in the mapped order due to
        // custom sort clause
        assertThat(found.get(0).getSymbol()).isEqualTo("ChildSymbol");
    }

    @Test
    @DisplayName("deleteByDocumentId successfully zeroes document dependencies")
    void testDeleteByDocumentId() {
        ScipOccurrence occurrence = new ScipOccurrence();
        occurrence.setDocumentId(100L);
        occurrence.setSymbol("Target");
        occurrence.setStartLine(1);
        occurrence.setStartChar(1);
        occurrence.setEndLine(2);
        occurrence.setEndChar(2);
        entityManager.persistAndFlush(occurrence);

        repository.deleteByDocumentId(100L);

        List<ScipOccurrence> occurrences = repository.findAll();
        assertThat(occurrences).isEmpty();
    }
}
