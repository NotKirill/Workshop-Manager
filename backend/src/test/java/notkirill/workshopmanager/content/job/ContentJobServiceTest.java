package notkirill.workshopmanager.content.job;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import notkirill.workshopmanager.content.ContentProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ContentJobServiceTest {
    private static final long ITEM = 9;

    private ContentJobRepository repository;
    private ContentJobService service;

    @BeforeEach
    void setUp() {
        repository = mock(ContentJobRepository.class);
        service = new ContentJobService(repository, mock(ContentProperties.class),
                                        mock(PlatformTransactionManager.class), Clock.systemUTC(),
                                        new SimpleMeterRegistry());
    }

    @Test
    void aRevisionWaitingForDeletionGetsNoSecondJob() {
        when(repository.existsByInternalMetadataIdAndTypeAndRevisionAndStatusIn(
                eq(ITEM), eq(ContentJobType.DELETE_REVISION), eq(2L), anyCollection())).thenReturn(true);

        service.requestDeleteRevision(ITEM, 2, null);

        verify(repository, never()).save(any());
    }

    @Test
    void aRevisionIsQueuedForDeletionOnce() {
        service.requestDeleteRevision(ITEM, 3, null);

        verify(repository).save(any(ContentJob.class));
    }
}
