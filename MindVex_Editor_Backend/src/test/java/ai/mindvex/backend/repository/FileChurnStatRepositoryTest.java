package ai.mindvex.backend.repository;

import ai.mindvex.backend.entity.FileChurnStat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.BeforeEach;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("FileChurnStatRepository Slice Tests")
class FileChurnStatRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private FileChurnStatRepository repository;

    @Test
    @DisplayName("findByUserIdAndRepoUrlAndFilePathAndWeekStart returns correct record")
    void testFindByCoordinates() {
        FileChurnStat stat = new FileChurnStat();
        stat.setUserId(1L);
        stat.setRepoUrl("http://repo.com");
        stat.setFilePath("src/Main.java");
        stat.setWeekStart(LocalDate.of(2023, 1, 1));
        stat.setChurnRate(BigDecimal.valueOf(10.5));
        entityManager.persistAndFlush(stat);

        Optional<FileChurnStat> found = repository.findByUserIdAndRepoUrlAndFilePathAndWeekStart(
                1L, "http://repo.com", "src/Main.java", LocalDate.of(2023, 1, 1));

        assertThat(found).isPresent();
        assertThat(found.get().getChurnRate().doubleValue()).isEqualTo(10.5);
    }

    @Test
    @DisplayName("findHotspots returns files with churn greater than threshold")
    void testFindHotspots() {
        LocalDate since = LocalDate.of(2023, 1, 1);

        FileChurnStat stat1 = new FileChurnStat();
        stat1.setUserId(1L);
        stat1.setRepoUrl("http://repo.com");
        stat1.setFilePath("src/Main.java");
        stat1.setWeekStart(since.plusDays(1));
        stat1.setChurnRate(BigDecimal.valueOf(30.0));
        entityManager.persist(stat1);

        FileChurnStat stat2 = new FileChurnStat();
        stat2.setUserId(1L);
        stat2.setRepoUrl("http://repo.com");
        stat2.setFilePath("src/Util.java");
        stat2.setWeekStart(since.plusDays(1));
        stat2.setChurnRate(BigDecimal.valueOf(15.0)); // Below threshold
        entityManager.persist(stat2);

        entityManager.flush();

        List<FileChurnStat> hotspots = repository.findHotspots(1L, "http://repo.com", since, 20.0);

        assertThat(hotspots).hasSize(1);
        assertThat(hotspots.get(0).getFilePath()).isEqualTo("src/Main.java");
    }

    @Test
    @DisplayName("findFileTrend returns correctly ordered entries")
    void testFindFileTrend() {
        LocalDate since = LocalDate.of(2023, 1, 1);

        FileChurnStat stat1 = new FileChurnStat();
        stat1.setUserId(1L);
        stat1.setRepoUrl("http://repo.com");
        stat1.setFilePath("src/Main.java");
        stat1.setWeekStart(since.plusDays(7));
        stat1.setChurnRate(BigDecimal.valueOf(10.0));
        entityManager.persist(stat1);

        FileChurnStat stat2 = new FileChurnStat();
        stat2.setUserId(1L);
        stat2.setRepoUrl("http://repo.com");
        stat2.setFilePath("src/Main.java");
        stat2.setWeekStart(since);
        stat2.setChurnRate(BigDecimal.valueOf(5.0));
        entityManager.persist(stat2);

        entityManager.flush();

        List<FileChurnStat> trend = repository.findFileTrend(1L, "http://repo.com", "src/Main.java", since);

        assertThat(trend).hasSize(2);
        assertThat(trend.get(0).getWeekStart()).isEqualTo(since); // ASC ordering
        assertThat(trend.get(1).getWeekStart()).isEqualTo(since.plusDays(7));
    }
}
