package notkirill.workshopmanager.item.sync;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import notkirill.workshopmanager.content.job.ContentJobService;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.item.shared.ItemMetadataInternal;
import notkirill.workshopmanager.modspace.ModspaceAdapter;
import notkirill.workshopmanager.modspace.ModspaceRegistry;
import notkirill.workshopmanager.modspace.ModspaceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class ItemSyncServiceTest {
    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

    private ItemInternalService internalService;
    private SourceFetchService sourceFetchService;
    private ItemSyncService service;
    private ItemMetadataInternal requested;

    @BeforeEach
    void setUp() {
        internalService = mock(ItemInternalService.class);
        sourceFetchService = mock(SourceFetchService.class);
        ModspaceAdapter steam = mock(ModspaceAdapter.class);
        when(steam.type()).thenReturn(ModspaceType.STEAM);
        ModspaceRegistry registry = mock(ModspaceRegistry.class);
        when(registry.all()).thenReturn(List.of(steam));
        service = new ItemSyncService(
                internalService, mock(PersonalItemService.class), registry, sourceFetchService,
                mock(ContentJobService.class), new ItemSyncProperties(null, null, null, null, null),
                Clock.fixed(NOW, ZoneOffset.UTC), new SimpleMeterRegistry()
        );
        requested = mock(ItemMetadataInternal.class);
        when(requested.getId()).thenReturn(7L);
        when(requested.getOriginalId()).thenReturn("105982362");
        when(internalService.findSyncRequests(ModspaceType.STEAM, 500)).thenReturn(List.of(requested));
    }

    @Test
    void requestedItemsAreSyncedAndTheirMarksCleared() {
        when(sourceFetchService.sync(ModspaceType.STEAM, List.of("105982362"))).thenReturn(List.of(
                new SyncOutcome("105982362", SyncStatus.SYNCED, 7, false, false)));

        ItemSyncService.SyncReport report = service.syncRequested();

        assertThat(report.synced()).isEqualTo(1);
        verify(internalService).clearSyncRequests(List.of(7L), OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC));
    }

    @Test
    void failedSyncKeepsTheMarksForTheNextRun() {
        when(sourceFetchService.sync(any(), any())).thenThrow(new IllegalStateException("Steam is down"));

        ItemSyncService.SyncReport report = service.syncRequested();

        assertThat(report.synced()).isZero();
        verify(internalService, never()).clearSyncRequests(any(), any());
    }

    @Test
    void scheduledSyncDoesNotTouchRequests() {
        when(internalService.findSyncCandidates(any(), any(), anyInt())).thenReturn(List.of(requested));
        when(sourceFetchService.sync(any(), any())).thenReturn(List.of());

        service.syncStale();

        verify(internalService, never()).clearSyncRequests(any(), any());
    }
}
