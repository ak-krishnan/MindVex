package ai.mindvex.backend.service;

import ai.mindvex.backend.repository.ScipDocumentRepository;
import ai.mindvex.backend.repository.ScipOccurrenceRepository;
import ai.mindvex.backend.repository.ScipSymbolInfoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("ScipIngestionService Unit Tests")
class ScipIngestionServiceTest {

    @Mock
    private ScipDocumentRepository documentRepo;

    @Mock
    private ScipOccurrenceRepository occurrenceRepo;

    @Mock
    private ScipSymbolInfoRepository symbolInfoRepo;

    @InjectMocks
    private ScipIngestionService scipIngestionService;

    @Test
    @DisplayName("ingest processes an empty protobuf stream gracefully")
    void testIngestEmptyStream() throws IOException {
        byte[] emptyProto = new byte[0];

        scipIngestionService.ingest(1L, "http://repo", new ByteArrayInputStream(emptyProto));

        verify(documentRepo, never()).save(any());
        verify(occurrenceRepo, never()).saveAll(any());
        verify(symbolInfoRepo, never()).save(any());
    }

    @Test
    @DisplayName("ingest ignores unknown protobuf tags without crashing")
    void testIngestUnknownTags() throws IOException {
        // Tag 99 (wire type 0 - varint) = (99 << 3) | 0 = 792
        // We encode it manually: 0x98, 0x06
        byte[] unknownProto = new byte[] { (byte) 0x98, 0x06, 0x01 };

        scipIngestionService.ingest(1L, "http://repo", new ByteArrayInputStream(unknownProto));

        verify(documentRepo, never()).save(any());
        verify(occurrenceRepo, never()).saveAll(any());
        verify(symbolInfoRepo, never()).save(any());
    }
}
