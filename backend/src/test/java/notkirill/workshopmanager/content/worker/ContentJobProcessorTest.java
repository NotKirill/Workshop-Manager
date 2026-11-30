package notkirill.workshopmanager.content.worker;

import notkirill.workshopmanager.content.ContentProperties;
import notkirill.workshopmanager.content.job.ContentJob;
import notkirill.workshopmanager.content.job.ContentJobError;
import notkirill.workshopmanager.content.job.ContentJobService;
import notkirill.workshopmanager.content.job.ContentJobType;
import notkirill.workshopmanager.content.revision.ContentRevisionService;
import notkirill.workshopmanager.content.usage.ContentQuotaService;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.item.shared.ItemProjectionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ContentJobProcessorTest {
    private ContentJobService jobService;
    private ContentRevisionService revisionService;
    private ContentJobProcessor processor;

    @BeforeEach
    void setUp() {
        jobService = mock(ContentJobService.class);
        revisionService = mock(ContentRevisionService.class);
        ContentProperties properties = new ContentProperties(
                null, null, null, null, null,
                new ContentProperties.Jobs(null, null, 3, null, null, null, Duration.ofDays(30)), null, null
        );
        processor = new ContentJobProcessor(
                jobService, revisionService, mock(ItemInternalService.class), mock(PersonalItemService.class),
                mock(ItemProjectionService.class), mock(ContentQuotaService.class), properties, List.of()
        );
    }

    @AfterEach
    void clearInterrupt() {
        Thread.interrupted();
    }

    @Test
    void interruptedJobGoesBackToTheQueueAndTheBatchStops() {
        ContentJob first = deleteAllJob();
        ContentJob second = deleteAllJob();
        when(jobService.claimNext()).thenReturn(Optional.of(first)).thenReturn(Optional.of(second));
        doAnswer(invocation -> {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("cancelled");
        }).when(revisionService).deleteRevisionsNow(anyLong());

        int processed = processor.processDueJobs();

        assertThat(processed).isEqualTo(1);
        verify(jobService).requeue(eq(first.getId()), anyString());
        verify(jobService, never()).fail(any(), any(), any(), anyBoolean());
        verify(jobService, times(1)).claimNext();
        assertThat(Thread.currentThread().isInterrupted()).isFalse();
    }

    @Test
    void failureWithoutInterruptCountsAsFailure() {
        ContentJob job = deleteAllJob();
        when(jobService.claimNext()).thenReturn(Optional.of(job)).thenReturn(Optional.empty());
        doThrow(new IllegalStateException("broken")).when(revisionService).deleteRevisionsNow(anyLong());

        int processed = processor.processDueJobs();

        assertThat(processed).isEqualTo(1);
        verify(jobService).fail(eq(job), any(), eq(ContentJobError.INTERNAL_ERROR), eq(true));
        verify(jobService, never()).requeue(anyLong(), anyString());
    }

    private static ContentJob deleteAllJob() {
        OffsetDateTime now = OffsetDateTime.now();
        return new ContentJob(10L, ContentJobType.DELETE_ALL, null, null, now, now);
    }
}
