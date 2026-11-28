package notkirill.workshopmanager.content;

import notkirill.workshopmanager.content.models.ItemContent;
import notkirill.workshopmanager.content.models.ItemContentRevision;
import notkirill.workshopmanager.content.repositories.ItemContentRevisionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class ContentStorageServiceTest {
    private static final long CONTENT_A = 10;
    private static final long CONTENT_B = 20;
    private static final long ITEM_A = 1;
    private static final long ITEM_B = 2;

    private ItemContentRevisionRepository revisionRepository;
    private ContentRevisionService revisionService;
    private ContentJobService jobService;
    private ContentStorageService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        revisionRepository = mock(ItemContentRevisionRepository.class);
        revisionService = mock(ContentRevisionService.class);
        jobService = mock(ContentJobService.class);
        service = new ContentStorageService(revisionRepository, revisionService, jobService);
        when(revisionRepository.findAll(any(Specification.class))).thenReturn(List.of(
                revision(CONTENT_A, 1, 100), revision(CONTENT_A, 2, 200), revision(CONTENT_A, 3, 300),
                revision(CONTENT_B, 1, 1000)
        ));
        List<ItemContent> contents = List.of(content(CONTENT_A, ITEM_A), content(CONTENT_B, ITEM_B));
        when(revisionService.findContentsById(anyCollection())).thenReturn(contents);
        when(revisionService.findContents(anyCollection())).thenReturn(contents);
    }

    @Test
    void keepLatestSparesTheNewestRevisionsPerItem() {
        ContentStorageService.CleanupResult result = service.preview(filter(null, Set.of(), 1));

        assertThat(result).isEqualTo(new ContentStorageService.CleanupResult(2, 1, 300));
    }

    @Test
    void excludedItemsAreLeftOut() {
        ContentStorageService.CleanupResult result = service.preview(filter(null, Set.of(ITEM_A), null));

        assertThat(result).isEqualTo(new ContentStorageService.CleanupResult(1, 1, 1000));
    }

    @Test
    void itemFilterWithoutBackupsMatchesNothing() {
        when(revisionService.findContents(Set.of(99L))).thenReturn(List.of());

        ContentStorageService.CleanupResult result = service.preview(filter(Set.of(99L), Set.of(), null));

        assertThat(result.revisions()).isZero();
    }

    @Test
    void queueDeletionCreatesOneJobPerMatchingRevision() {
        service.queueDeletion(filter(null, Set.of(ITEM_A), null), 5);

        verify(jobService).requestDeleteRevision(ITEM_B, 1L, 5L);
        verify(jobService, times(1)).requestDeleteRevision(anyLong(), anyLong(), any());
    }

    private static ContentStorageService.CleanupFilter filter(Set<Long> items, Set<Long> excluded, Integer keepLatest) {
        return new ContentStorageService.CleanupFilter(false, items, excluded, null, null, null, keepLatest);
    }

    private static ItemContentRevision revision(long contentId, long revision, long size) {
        return new ItemContentRevision(contentId, revision, "key", "file.zip", size, null, null, null);
    }

    private static ItemContent content(long contentId, long internalId) {
        ItemContent content = mock(ItemContent.class);
        when(content.getId()).thenReturn(contentId);
        when(content.getInternalMetadataId()).thenReturn(internalId);
        return content;
    }
}
