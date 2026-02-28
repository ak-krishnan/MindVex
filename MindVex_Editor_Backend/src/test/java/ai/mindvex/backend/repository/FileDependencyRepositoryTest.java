package ai.mindvex.backend.repository;

import ai.mindvex.backend.entity.FileDependency;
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
@DisplayName("FileDependencyRepository Slice Tests")
class FileDependencyRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private FileDependencyRepository repository;

    @BeforeEach
    void setUp() {
        entityManager.getEntityManager().createNativeQuery("CREATE SCHEMA IF NOT EXISTS code_graph").executeUpdate();
    }

    @Test
    @DisplayName("findByUserIdAndRepoUrl returns all edges for the repo")
    void testFindByCoordinates() {
        FileDependency edge1 = new FileDependency(1L, "http://repo", "A.java", "B.java", "import");
        FileDependency edge2 = new FileDependency(1L, "http://repo", "B.java", "C.java", "reference");
        FileDependency otherEdge = new FileDependency(2L, "http://repo2", "X.java", "Y.java", "import");

        entityManager.persist(edge1);
        entityManager.persist(edge2);
        entityManager.persist(otherEdge);
        entityManager.flush();

        List<FileDependency> deps = repository.findByUserIdAndRepoUrl(1L, "http://repo");
        assertThat(deps).hasSize(2);
    }

    @Test
    @DisplayName("findByUserIdAndRepoUrlAndSourceFile returns targeted direct edges")
    void testFindBySource() {
        FileDependency edge1 = new FileDependency(1L, "http://repo", "A.java", "B.java", "import");
        FileDependency edge2 = new FileDependency(1L, "http://repo", "A.java", "C.java", "reference");
        entityManager.persist(edge1);
        entityManager.persist(edge2);
        entityManager.flush();

        List<FileDependency> directDeps = repository.findByUserIdAndRepoUrlAndSourceFile(1L, "http://repo", "A.java");
        assertThat(directDeps).hasSize(2);
    }

    @Test
    @DisplayName("deleteByUserIdAndRepoUrl successfully bulk deletes edges")
    void testDeleteByCoordinates() {
        FileDependency edge = new FileDependency(1L, "http://repo", "A.java", "B.java", "import");
        entityManager.persistAndFlush(edge);

        repository.deleteByUserIdAndRepoUrl(1L, "http://repo");

        assertThat(repository.findByUserIdAndRepoUrl(1L, "http://repo")).isEmpty();
    }

    @Test
    @DisplayName("findAllEdgesRaw returns correct data footprint")
    void testFindAllEdgesRaw() {
        FileDependency edge = new FileDependency(1L, "http://repo", "A.java", "B.java", "import");
        entityManager.persistAndFlush(edge);

        List<Object[]> rawEdges = repository.findAllEdgesRaw(1L, "http://repo");
        assertThat(rawEdges).hasSize(1);
        assertThat(rawEdges.get(0)[0]).isEqualTo("A.java");
    }
}
