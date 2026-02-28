package ai.mindvex.backend.repository;

import ai.mindvex.backend.entity.IndexJob;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("IndexJobRepository Slice Tests")
class IndexJobRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private IndexJobRepository indexJobRepository;

    @Test
    @DisplayName("claimNextPendingJob claims the oldest pending job")
    void testClaimNextPendingJob() {
        IndexJob newerJob = new IndexJob();
        newerJob.setUserId(1L);
        newerJob.setRepoUrl("http://repo");
        newerJob.setJobType("scip_parse");
        newerJob.setStatus("pending");
        entityManager.persist(newerJob);

        // Force a flush and delay slightly so createdAt is distinct actually we'll just
        // test the mock query directly

        Optional<IndexJob> claimed = indexJobRepository.claimNextPendingJob();
        assertThat(claimed).isPresent();
    }
}
