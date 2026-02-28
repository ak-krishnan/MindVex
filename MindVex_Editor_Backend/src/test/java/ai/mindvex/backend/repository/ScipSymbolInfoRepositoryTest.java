package ai.mindvex.backend.repository;

import ai.mindvex.backend.entity.ScipSymbolInfo;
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
@DisplayName("ScipSymbolInfoRepository Slice Tests")
class ScipSymbolInfoRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ScipSymbolInfoRepository repository;

    @BeforeEach
    void setUp() {
        entityManager.getEntityManager().createNativeQuery("CREATE SCHEMA IF NOT EXISTS code_intelligence")
                .executeUpdate();
    }

    @Test
    @DisplayName("findByUserIdAndRepoUrlAndSymbol locates exact symbol")
    void testFindByCoordinates() {
        ScipSymbolInfo symbolInfo = new ScipSymbolInfo();
        symbolInfo.setUserId(3L);
        symbolInfo.setRepoUrl("http://scip.repo");
        symbolInfo.setSymbol("my.custom.Package");
        symbolInfo.setDocumentation("Custom Package Documentation");
        entityManager.persistAndFlush(symbolInfo);

        Optional<ScipSymbolInfo> found = repository.findByUserIdAndRepoUrlAndSymbol(
                3L, "http://scip.repo", "my.custom.Package");

        assertThat(found).isPresent();
        assertThat(found.get().getDocumentation()).isEqualTo("Custom Package Documentation");
    }
}
