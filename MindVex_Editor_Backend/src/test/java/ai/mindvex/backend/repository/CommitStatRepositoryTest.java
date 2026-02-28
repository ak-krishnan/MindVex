package ai.mindvex.backend.repository;

import ai.mindvex.backend.entity.CommitStat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.BeforeEach;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("CommitStatRepository Slice Tests")
class CommitStatRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private CommitStatRepository commitStatRepository;

    @BeforeEach
    void setUp() {
        entityManager.getEntityManager().createNativeQuery("CREATE SCHEMA IF NOT EXISTS git_analytics").executeUpdate();
    }

    @Test
    @DisplayName("existsByUserIdAndRepoUrlAndCommitHash returns true when exists")
    void testExistsByUserIdAndRepoUrlAndCommitHash_Found() {
        CommitStat commitStat = new CommitStat();
        commitStat.setUserId(10L);
        commitStat.setRepoUrl("http://repo.com");
        commitStat.setCommitHash("abcdef123");
        commitStat.setAuthorEmail("test@test.com");
        commitStat.setMessage("Msg");
        entityManager.persistAndFlush(commitStat);

        boolean exists = commitStatRepository.existsByUserIdAndRepoUrlAndCommitHash(10L, "http://repo.com",
                "abcdef123");
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("existsByUserIdAndRepoUrlAndCommitHash returns false when missing")
    void testExistsByUserIdAndRepoUrlAndCommitHash_NotFound() {
        boolean exists = commitStatRepository.existsByUserIdAndRepoUrlAndCommitHash(10L, "http://repo.com", "missing");
        assertThat(exists).isFalse();
    }
}
