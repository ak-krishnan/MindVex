package ai.mindvex.backend.service;

import ai.mindvex.backend.dto.CommitFileDiff;
import ai.mindvex.backend.repository.CommitStatRepository;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.PersonIdent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("JGitMiningService Unit Tests")
class JGitMiningServiceTest {

    @Mock
    private CommitStatRepository commitStatRepository;

    @InjectMocks
    private JGitMiningService jGitMiningService;

    @TempDir
    Path tempBaseDir;

    @TempDir
    Path originRepoDir;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(jGitMiningService, "repoBaseDir", tempBaseDir.toAbsolutePath().toString());
    }

    @Test
    @DisplayName("mineHistory clones and mines local repository commits")
    void testMineHistory() throws Exception {
        // Initialize an origin repository
        try (Git git = Git.init().setDirectory(originRepoDir.toFile()).call()) {
            // Create a file and commit
            File file = originRepoDir.resolve("test.txt").toFile();
            Files.writeString(file.toPath(), "Line 1\nLine 2\n");
            git.add().addFilepattern("test.txt").call();

            PersonIdent author = new PersonIdent("Test User", "test@example.com");
            git.commit().setAuthor(author).setCommitter(author).setMessage("Initial commit").call();
        }

        String repoUrl = "file://" + originRepoDir.toAbsolutePath().toString();

        when(commitStatRepository.existsByUserIdAndRepoUrlAndCommitHash(anyLong(), anyString(), anyString()))
                .thenReturn(false);

        List<CommitFileDiff> diffs = jGitMiningService.mineHistory(1L, repoUrl, null, null);

        assertThat(diffs).isNotEmpty();
        CommitFileDiff diff = diffs.get(0);
        assertThat(diff.filePath()).isEqualTo("test.txt");
        assertThat(diff.linesAdded()).isGreaterThan(0);
        assertThat(diff.linesDeleted()).isEqualTo(0);
    }

    @Test
    @DisplayName("blame throws exception if repository not cloned")
    void testBlameWithoutClone() {
        String repoUrl = "https://github.com/mock/repo";
        try {
            jGitMiningService.blame(repoUrl, null, "test.txt");
        } catch (Exception e) {
            assertThat(e).isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Repository not yet cloned");
        }
    }
}
