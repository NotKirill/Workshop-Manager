package notkirill.workshopmanager.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import notkirill.workshopmanager.author.refresh.AuthorRefreshService;
import notkirill.workshopmanager.content.job.ContentJobService;
import notkirill.workshopmanager.content.upload.ContentUploadService;
import notkirill.workshopmanager.content.usage.ContentUsageService;
import notkirill.workshopmanager.game.lookup.GameLookupService;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.media.MediaItemService;
import notkirill.workshopmanager.media.source.MediaSourceSyncService;
import notkirill.workshopmanager.ratelimit.ThirdPartyRateLimitService;
import notkirill.workshopmanager.user.UserService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class DomainGaugesTest {
    @Test
    void storageTotalsAreReadOnceForAllTheirGauges() {
        ContentUsageService usage = mock(ContentUsageService.class);
        MediaItemService media = mock(MediaItemService.class);
        when(usage.totals()).thenReturn(new ContentUsageService.Totals(100, 20));
        when(media.storageTotals()).thenReturn(new MediaItemService.StorageTotals(7, 3));
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        new DomainGauges(mock(ItemInternalService.class), mock(ContentJobService.class),
                         mock(ContentUploadService.class), mock(UserService.class), mock(AuthorRefreshService.class),
                         mock(GameLookupService.class), mock(MediaSourceSyncService.class),
                         mock(ThirdPartyRateLimitService.class), usage, media, List.of()).bindTo(registry);

        double shared = registry.get("workshop.storage").tag("kind", "shared_backups").gauge().value();
        double uploads = registry.get("workshop.storage").tag("kind", "uploads").gauge().value();
        double source = registry.get("workshop.storage").tag("kind", "source_media").gauge().value();
        double own = registry.get("workshop.storage").tag("kind", "own_media").gauge().value();

        assertThat(List.of(shared, uploads, source, own)).containsExactly(100.0, 20.0, 7.0, 3.0);
        verify(usage, times(1)).totals();
        verify(media, times(1)).storageTotals();
    }
}
