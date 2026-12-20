package com.editor.core.service;

import com.editor.core.model.document.DocumentSnapshot;
import com.editor.core.model.document.YjsUpdateLog;
import com.editor.core.repository.document.DocumentSnapshotRepository;
import com.editor.core.repository.document.YjsUpdateLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentSyncServiceTest {

    @Mock
    private DocumentSnapshotRepository snapshotRepository;
    @Mock
    private YjsUpdateLogRepository updateLogRepository;
    @Mock
    private RedisTemplate<String, byte[]> redisTemplate;

    @InjectMocks
    private DocumentSyncService documentSyncService;

    @Test
    void saveSnapshot_ignoresEmptyOrTinyState() {
        documentSyncService.saveSnapshot("ws1", "main", new byte[]{1, 2, 3, 4});
        documentSyncService.saveSnapshot("ws1", "main", null);

        verify(snapshotRepository, never()).save(any());
        verify(updateLogRepository, never()).deleteByWorkspaceIdAndDocumentName(any(), any());
    }

    @Test
    void saveSnapshot_persistsStateAndPrunesDeltaLogs() {
        byte[] state = "valid-yjs-crdt-state".getBytes(StandardCharsets.UTF_8);
        when(snapshotRepository.findByWorkspaceIdAndDocumentName("ws1", "main")).thenReturn(Optional.empty());
        when(snapshotRepository.save(any(DocumentSnapshot.class))).thenAnswer(inv -> inv.getArgument(0));

        documentSyncService.saveSnapshot("ws1", "main", state);

        verify(snapshotRepository).save(argThat(s ->
                "ws1".equals(s.getWorkspaceId()) && "main".equals(s.getDocumentName()) && s.getYjsState().length == state.length));
        verify(updateLogRepository).deleteByWorkspaceIdAndDocumentName("ws1", "main");
    }

    @Test
    @SuppressWarnings("unchecked")
    void getInitialState_recoversBaseSnapshotAndOrderedTrailingUpdates() {
        byte[] baseState = "base-snapshot-bytes".getBytes(StandardCharsets.UTF_8);
        byte[] delta1 = "delta-1".getBytes(StandardCharsets.UTF_8);
        byte[] delta2 = "delta-2".getBytes(StandardCharsets.UTF_8);

        DocumentSnapshot snapshot = DocumentSnapshot.builder()
                .workspaceId("ws1")
                .documentName("main")
                .yjsState(baseState)
                .updatedAt(Instant.now())
                .build();

        when(snapshotRepository.findByWorkspaceIdAndDocumentName("ws1", "main"))
                .thenReturn(Optional.of(snapshot));
        when(updateLogRepository.findByWorkspaceIdAndDocumentNameOrderByTimestampAsc("ws1", "main"))
                .thenReturn(List.of(
                        YjsUpdateLog.builder().updatePayload(delta1).timestamp(Instant.now()).build(),
                        YjsUpdateLog.builder().updatePayload(delta2).timestamp(Instant.now()).build()
                ));

        Map<String, Object> recovered = documentSyncService.getInitialState("ws1", "main");

        assertEquals(Base64.getEncoder().encodeToString(baseState), recovered.get("yjsStateBase64"));
        List<String> updates = (List<String>) recovered.get("updatesBase64");
        assertEquals(2, updates.size());
        assertEquals(Base64.getEncoder().encodeToString(delta1), updates.get(0));
        assertEquals(Base64.getEncoder().encodeToString(delta2), updates.get(1));
    }
}
