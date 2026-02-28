package ai.mindvex.backend.service;

import ai.mindvex.backend.entity.FileDependency;
import ai.mindvex.backend.repository.FileDependencyRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DependencyEngine Unit Tests")
class DependencyEngineTest {

    @Mock
    private FileDependencyRepository depRepo;

    @Mock
    private JdbcTemplate jdbc;

    @InjectMocks
    private DependencyEngine dependencyEngine;

    @Test
    @DisplayName("extractEdges deletes old edges and saves parsed edges from JDBC template")
    @SuppressWarnings("unchecked")
    void testExtractEdges() throws SQLException {
        Long userId = 1L;
        String repoUrl = "http://repo";

        ResultSet mockRs = mock(ResultSet.class);
        when(mockRs.getString("source_file")).thenReturn("src/A.java");
        when(mockRs.getString("target_file")).thenReturn("src/B.java");
        when(mockRs.getString("dep_type")).thenReturn("reference");

        doAnswer(invocation -> {
            RowCallbackHandler handler = invocation.getArgument(1);
            handler.processRow(mockRs);
            return null;
        }).when(jdbc).query(anyString(), any(RowCallbackHandler.class), any(), any(), any(), any(), any(), any());

        int result = dependencyEngine.extractEdges(userId, repoUrl);

        assertThat(result).isEqualTo(1);
        verify(depRepo).deleteByUserIdAndRepoUrl(userId, repoUrl);

        ArgumentCaptor<List<FileDependency>> captor = ArgumentCaptor.forClass(List.class);
        verify(depRepo).saveAll(captor.capture());

        List<FileDependency> saved = captor.getValue();
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).getSourceFile()).isEqualTo("src/A.java");
        assertThat(saved.get(0).getTargetFile()).isEqualTo("src/B.java");
    }

    @Test
    @DisplayName("buildTransitiveDeps parses rows into graph struct")
    void testBuildTransitiveDeps() {
        Long userId = 1L;
        String repoUrl = "http://repo";
        String rootFile = "src/A.java";
        int maxDepth = 2;

        Object[] row1 = { "src/A.java", "src/B.java", 1, false };
        Object[] row2 = { "src/B.java", "src/C.java", 2, true };

        when(depRepo.findTransitiveDeps(userId, repoUrl, rootFile, maxDepth))
                .thenReturn(java.util.Arrays.asList(row1, row2));

        Map<String, Object> result = dependencyEngine.buildTransitiveDeps(userId, repoUrl, rootFile, maxDepth);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> edges = (List<Map<String, Object>>) result.get("edges");
        @SuppressWarnings("unchecked")
        List<String> cycles = (List<String>) result.get("cycles");

        assertThat(edges).hasSize(2);
        assertThat(edges.get(0).get("source")).isEqualTo("src/A.java");
        assertThat(edges.get(1).get("cycle")).isEqualTo(true);

        assertThat(cycles).containsExactly("src/B.java → src/C.java");
    }

    @Test
    @DisplayName("getAllEdgesRaw delegates to repository")
    void testGetAllEdgesRaw() {
        Object[] raw1 = { "src/A.java", "src/B.java" };
        when(depRepo.findAllEdgesRaw(1L, "http://repo")).thenReturn(java.util.Collections.singletonList(raw1));

        List<Object[]> result = dependencyEngine.getAllEdgesRaw(1L, "http://repo");
        assertThat(result).hasSize(1);
    }
}
