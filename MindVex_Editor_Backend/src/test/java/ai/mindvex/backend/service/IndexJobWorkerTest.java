package ai.mindvex.backend.service;

import ai.mindvex.backend.entity.IndexJob;
import ai.mindvex.backend.repository.IndexJobRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("IndexJobWorker Unit Tests")
class IndexJobWorkerTest {

    @Mock
    private IndexJobRepository indexJobRepository;

    @Mock
    private ScipIngestionService scipIngestionService;

    @InjectMocks
    private IndexJobWorker indexJobWorker;

    @Test
    @DisplayName("processNextJob skips if no pending job")
    void testProcessNextJobEmpty() throws IOException {
        when(indexJobRepository.claimNextPendingJob()).thenReturn(Optional.empty());
        indexJobWorker.processNextJob();
        verify(indexJobRepository, never()).save(any());
        verify(scipIngestionService, never()).ingest(any(), any(), any());
    }

    @Test
    @DisplayName("processNextJob processes successfully and deletes payload")
    void testProcessNextJobSuccess(@TempDir Path tempDir) throws IOException {
        Path payloadFile = tempDir.resolve("payload.scip");
        Files.writeString(payloadFile, "mock-scip-content");

        IndexJob job = new IndexJob();
        job.setId(1L);
        job.setUserId(2L);
        job.setRepoUrl("https://github.com/mock/repo");
        job.setPayloadPath(payloadFile.toAbsolutePath().toString());
        job.setStatus("pending");

        when(indexJobRepository.claimNextPendingJob()).thenReturn(Optional.of(job));

        indexJobWorker.processNextJob();

        verify(scipIngestionService, times(1)).ingest(eq(2L), eq("https://github.com/mock/repo"),
                any(InputStream.class));
        verify(indexJobRepository, times(2)).save(job);
        assertThat(job.getStatus()).isEqualTo("done");
        assertThat(job.getFinishedAt()).isNotNull();
        assertThat(Files.exists(payloadFile)).isFalse();
    }

    @Test
    @DisplayName("processNextJob handles ingestion failure and marks job failed")
    void testProcessNextJobFailure(@TempDir Path tempDir) throws IOException {
        Path payloadFile = tempDir.resolve("payload.scip");
        Files.writeString(payloadFile, "mock-content");

        IndexJob job = new IndexJob();
        job.setId(1L);
        job.setUserId(2L);
        job.setRepoUrl("https://github.com/mock/repo");
        job.setPayloadPath(payloadFile.toAbsolutePath().toString());

        when(indexJobRepository.claimNextPendingJob()).thenReturn(Optional.of(job));
        doThrow(new RuntimeException("Ingestion error")).when(scipIngestionService)
                .ingest(anyLong(), anyString(), any(InputStream.class));

        indexJobWorker.processNextJob();

        verify(indexJobRepository, times(2)).save(job);
        assertThat(job.getStatus()).isEqualTo("failed");
        assertThat(job.getErrorMsg()).isEqualTo("Ingestion error");
        assertThat(job.getFinishedAt()).isNotNull();
    }
}
