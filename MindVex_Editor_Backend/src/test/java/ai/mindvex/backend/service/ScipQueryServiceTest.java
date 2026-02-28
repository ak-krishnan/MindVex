package ai.mindvex.backend.service;

import ai.mindvex.backend.dto.HoverResponse;
import ai.mindvex.backend.entity.ScipDocument;
import ai.mindvex.backend.entity.ScipOccurrence;
import ai.mindvex.backend.entity.ScipSymbolInfo;
import ai.mindvex.backend.repository.ScipDocumentRepository;
import ai.mindvex.backend.repository.ScipOccurrenceRepository;
import ai.mindvex.backend.repository.ScipSymbolInfoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ScipQueryService Unit Tests")
class ScipQueryServiceTest {

    @Mock
    private ScipDocumentRepository documentRepo;

    @Mock
    private ScipOccurrenceRepository occurrenceRepo;

    @Mock
    private ScipSymbolInfoRepository symbolInfoRepo;

    @InjectMocks
    private ScipQueryService scipQueryService;

    @Test
    @DisplayName("getHover returns empty when document not found")
    void testGetHoverDocNotFound() {
        when(documentRepo.findByUserIdAndRepoUrlAndRelativeUri(anyLong(), anyString(), anyString()))
                .thenReturn(Optional.empty());

        Optional<HoverResponse> hover = scipQueryService.getHover(1L, "http://repo", "test.java", 1, 1);
        assertThat(hover).isEmpty();
    }

    @Test
    @DisplayName("getHover returns empty when no occurrences at position")
    void testGetHoverNoOccurrences() {
        ScipDocument doc = new ScipDocument();
        doc.setId(10L);

        when(documentRepo.findByUserIdAndRepoUrlAndRelativeUri(anyLong(), anyString(), anyString()))
                .thenReturn(Optional.of(doc));
        when(occurrenceRepo.findAtPosition(10L, 1, 1)).thenReturn(Collections.emptyList());

        Optional<HoverResponse> hover = scipQueryService.getHover(1L, "http://repo", "test.java", 1, 1);
        assertThat(hover).isEmpty();
    }

    @Test
    @DisplayName("getHover returns hover response with symbol info")
    void testGetHoverSuccess() {
        ScipDocument doc = new ScipDocument();
        doc.setId(10L);

        ScipOccurrence occ = ScipOccurrence.builder()
                .symbol("local 1")
                .startLine(1).startChar(1)
                .endLine(1).endChar(5)
                .build();

        ScipSymbolInfo info = ScipSymbolInfo.builder()
                .symbol("local 1")
                .displayName("myFunction")
                .documentation("This is a function")
                .signatureDoc("void myFunction()")
                .build();

        when(documentRepo.findByUserIdAndRepoUrlAndRelativeUri(1L, "http://repo", "test.java"))
                .thenReturn(Optional.of(doc));
        when(occurrenceRepo.findAtPosition(10L, 1, 2)).thenReturn(List.of(occ));
        when(symbolInfoRepo.findByUserIdAndRepoUrlAndSymbol(1L, "http://repo", "local 1"))
                .thenReturn(Optional.of(info));

        Optional<HoverResponse> hover = scipQueryService.getHover(1L, "http://repo", "test.java", 1, 2);

        assertThat(hover).isPresent();
        HoverResponse res = hover.get();
        assertThat(res.getSymbol()).isEqualTo("local 1");
        assertThat(res.getDisplayName()).isEqualTo("myFunction");
        assertThat(res.getDocumentation()).isEqualTo("This is a function");
        assertThat(res.getSignatureDoc()).isEqualTo("void myFunction()");
        assertThat(res.getStartLine()).isEqualTo(1);
    }
}
