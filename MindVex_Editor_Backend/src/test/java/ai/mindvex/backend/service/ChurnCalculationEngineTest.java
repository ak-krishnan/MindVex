package ai.mindvex.backend.service;

import ai.mindvex.backend.dto.CommitFileDiff;
import ai.mindvex.backend.entity.FileChurnStat;
import ai.mindvex.backend.repository.FileChurnStatRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
@DisplayName("ChurnCalculationEngine Unit Tests")
class ChurnCalculationEngineTest {

    @Mock
    private FileChurnStatRepository churnStatRepository;

    @InjectMocks
    private ChurnCalculationEngine churnCalculationEngine;

    @Test
    @DisplayName("aggregate groups raw diffs and upserts into database")
    void testAggregate() {
        // Arrange
        Long userId = 1L;
        String repoUrl = "https://github.com/mock/repo";

        // Two commits affecting same file in same week
        Instant committedAt = Instant.parse("2023-10-18T10:00:00Z"); // A Wednesday
        LocalDate weekStart = LocalDate.of(2023, 10, 16); // The Monday

        CommitFileDiff diff1 = new CommitFileDiff("hash1", "a.java", committedAt, "user@example.com", 10, 2);
        CommitFileDiff diff2 = new CommitFileDiff("hash2", "a.java", committedAt.plusSeconds(3600), "user@example.com",
                5, 1);

        when(churnStatRepository.findByUserIdAndRepoUrlAndFilePathAndWeekStart(
                eq(userId), eq(repoUrl), eq("a.java"), eq(weekStart)))
                .thenReturn(Optional.empty());

        // Act
        churnCalculationEngine.aggregate(userId, repoUrl, List.of(diff1, diff2));

        // Assert
        ArgumentCaptor<FileChurnStat> captor = ArgumentCaptor.forClass(FileChurnStat.class);
        verify(churnStatRepository, times(1)).save(captor.capture());

        FileChurnStat savedStat = captor.getValue();
        assertThat(savedStat.getUserId()).isEqualTo(userId);
        assertThat(savedStat.getRepoUrl()).isEqualTo(repoUrl);
        assertThat(savedStat.getFilePath()).isEqualTo("a.java");
        assertThat(savedStat.getWeekStart()).isEqualTo(weekStart);

        // 10 + 5 added, 2 + 1 deleted
        assertThat(savedStat.getLinesAdded()).isEqualTo(15);
        assertThat(savedStat.getLinesDeleted()).isEqualTo(3);
        assertThat(savedStat.getCommitCount()).isEqualTo(2);

        // Rate = (15 + 3) / max(15, 50) * 100 = 18 / 50 * 100 = 36%
        assertThat(savedStat.getChurnRate()).isEqualByComparingTo(BigDecimal.valueOf(36.00));
    }
}
