package notkirill.workshopmanager.content.orphan;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import notkirill.workshopmanager.content.job.ContentJobService;
import notkirill.workshopmanager.content.revision.ContentRevisionService;
import notkirill.workshopmanager.item.enums.ItemLifecycleState;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.item.shared.ItemMetadataInternal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

class ContentOrphanServiceTest {
    private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");

    private ContentOrphanRepository repository;
    private ContentRevisionService revisionService;
    private ContentJobService jobService;
    private PersonalItemService personalService;
    private ItemInternalService internalService;
    private ContentOrphanService service;

    @BeforeEach
    void setUp() {
        repository = mock(ContentOrphanRepository.class);
        revisionService = mock(ContentRevisionService.class);
        jobService = mock(ContentJobService.class);
        personalService = mock(PersonalItemService.class);
        internalService = mock(ItemInternalService.class);
        service = new ContentOrphanService(
                repository, revisionService, jobService, personalService, internalService,
                new ContentOrphanProperties(true, null, Duration.ofDays(7), 50),
                mock(PlatformTransactionManager.class), Clock.fixed(NOW, ZoneOffset.UTC), new SimpleMeterRegistry()
        );
    }

    @Test
    void expiredOrphanGetsDeletionJobsForItsSharedRevisions() {
        ContentOrphan orphan = orphan(5);
        when(repository.claimExpired(any(), anyInt())).thenReturn(List.of(orphan));
        when(personalService.findKeeperIds(5)).thenReturn(List.of());
        when(revisionService.sharedRevisionNumbers(5)).thenReturn(List.of(3L, 2L));

        ContentOrphanService.OrphanReport report = service.run();

        verify(jobService).requestDeleteRevision(eq(5L), eq(3L), isNull());
        verify(jobService).requestDeleteRevision(eq(5L), eq(2L), isNull());
        assertThat(report.deletedItems()).isEqualTo(1);
        assertThat(report.deletedRevisions()).isEqualTo(2);
    }

    @Test
    void orphanKeptAgainIsRevivedInsteadOfDeleted() {
        ContentOrphan orphan = orphan(5);
        when(repository.claimExpired(any(), anyInt())).thenReturn(List.of(orphan));
        when(personalService.findKeeperIds(5)).thenReturn(List.of(9L));

        ContentOrphanService.OrphanReport report = service.run();

        verify(jobService, never()).requestDeleteRevision(anyLong(), anyLong(), any());
        verify(repository).delete(orphan);
        assertThat(report.revived()).isEqualTo(1);
    }

    @Test
    void onlyOrphansOlderThanTheGracePeriodAreClaimed() {
        service.run();

        verify(repository).claimExpired(OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC).minusDays(7), 50);
    }

    @Test
    void unkeptActiveItemWithSharedBackupsIsMarkedNow() {
        when(revisionService.internalIdsWithSharedRevisions()).thenReturn(Set.of(5L, 6L, 7L));
        when(personalService.findKept(Set.of(5L, 6L, 7L))).thenReturn(Set.of(6L));
        ItemMetadataInternal active = internal(5, ItemLifecycleState.ACTIVE);
        ItemMetadataInternal orphanedItem = internal(7, ItemLifecycleState.ORPHANED);
        when(internalService.findAll(Set.of(5L, 7L))).thenReturn(Map.of(5L, active, 7L, orphanedItem));

        ContentOrphanService.OrphanReport report = service.run();

        ArgumentCaptor<List<ContentOrphan>> saved = ArgumentCaptor.captor();
        verify(repository).saveAll(saved.capture());
        assertThat(saved.getValue()).extracting(ContentOrphan::getInternalMetadataId).containsExactly(5L);
        assertThat(saved.getValue().getFirst().getOrphanedAt()).isEqualTo(OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC));
        assertThat(report.marked()).isEqualTo(1);
    }

    @Test
    void markOfAnItemKeptAgainIsRemovedAndAnExistingMarkKeepsItsDate() {
        ContentOrphan keptAgain = orphan(5);
        ContentOrphan stillUnkept = orphan(6);
        when(revisionService.internalIdsWithSharedRevisions()).thenReturn(Set.of(5L, 6L));
        when(personalService.findKept(Set.of(5L, 6L))).thenReturn(Set.of(5L));
        when(repository.findAll()).thenReturn(List.of(keptAgain, stillUnkept));

        ContentOrphanService.OrphanReport report = service.run();

        verify(repository).delete(keptAgain);
        verify(repository, never()).delete(stillUnkept);
        verify(internalService).findAll(Set.of());
        assertThat(report.revived()).isEqualTo(1);
    }

    @Test
    void lastKeeperDroppingMarksTheItemForThem() {
        when(personalService.findKeeperIds(5)).thenReturn(List.of());
        when(revisionService.sharedRevisionNumbers(5)).thenReturn(List.of(1L));
        when(repository.findById(5L)).thenReturn(Optional.empty());

        service.onDropped(5, 9);

        ArgumentCaptor<ContentOrphan> saved = ArgumentCaptor.captor();
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getDroppedByUserId()).isEqualTo(9L);
        assertThat(saved.getValue().getOrphanedAt()).isEqualTo(OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC));
    }

    @Test
    void droppingWhileOthersStillKeepChangesNothing() {
        when(personalService.findKeeperIds(5)).thenReturn(List.of(3L));

        service.onDropped(5, 9);

        verify(repository, never()).save(any());
    }

    @Test
    void droppingAnAlreadyMarkedItemKeepsItsDateAndMovesTheCost() {
        ContentOrphan existing = new ContentOrphan(5, OffsetDateTime.parse("2026-11-01T00:00:00Z"));
        when(personalService.findKeeperIds(5)).thenReturn(List.of());
        when(revisionService.sharedRevisionNumbers(5)).thenReturn(List.of(1L));
        when(repository.findById(5L)).thenReturn(Optional.of(existing));

        service.onDropped(5, 9);

        assertThat(existing.getOrphanedAt()).isEqualTo(OffsetDateTime.parse("2026-11-01T00:00:00Z"));
        assertThat(existing.getDroppedByUserId()).isEqualTo(9L);
    }

    private static ItemMetadataInternal internal(long id, ItemLifecycleState state) {
        ItemMetadataInternal internal = mock(ItemMetadataInternal.class);
        when(internal.getId()).thenReturn(id);
        when(internal.getLifecycleState()).thenReturn(state);
        return internal;
    }

    private static ContentOrphan orphan(long internalId) {
        ContentOrphan orphan = mock(ContentOrphan.class);
        when(orphan.getInternalMetadataId()).thenReturn(internalId);
        return orphan;
    }
}
