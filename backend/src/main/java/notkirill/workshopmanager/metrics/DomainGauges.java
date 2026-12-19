package notkirill.workshopmanager.metrics;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import notkirill.workshopmanager.author.refresh.AuthorRefreshService;
import notkirill.workshopmanager.content.job.ContentJobService;
import notkirill.workshopmanager.content.job.ContentJobStatus;
import notkirill.workshopmanager.content.upload.ContentUploadService;
import notkirill.workshopmanager.content.usage.ContentUsageService;
import notkirill.workshopmanager.game.lookup.GameLookupService;
import notkirill.workshopmanager.item.enums.ItemLifecycleState;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.media.MediaItemService;
import notkirill.workshopmanager.media.source.MediaSourceSyncService;
import notkirill.workshopmanager.ratelimit.ThirdPartyApi;
import notkirill.workshopmanager.ratelimit.ThirdPartyRateLimitService;
import notkirill.workshopmanager.user.UserService;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

// Long TODO: split if class will grow
@Component
public class DomainGauges implements MeterBinder {
    private static final Set<ContentJobStatus> JOB_STATUSES =
            Set.of(ContentJobStatus.PENDING, ContentJobStatus.RUNNING, ContentJobStatus.FAILED);
    private static final Duration STORAGE_TOTALS_TTL = Duration.ofMinutes(1);

    private final ItemInternalService internalService;
    private final ContentJobService contentJobService;
    private final ContentUploadService contentUploadService;
    private final UserService userService;
    private final AuthorRefreshService authorRefreshService;
    private final GameLookupService gameLookupService;
    private final MediaSourceSyncService mediaSourceSyncService;
    private final ThirdPartyRateLimitService rateLimitService;
    private final Memo<ContentUsageService.Totals> contentTotals;
    private final Memo<MediaItemService.StorageTotals> mediaTotals;
    private final List<ThirdPartyApi> apis;

    @Autowired
    public DomainGauges(ItemInternalService internalService, ContentJobService contentJobService,
                        ContentUploadService contentUploadService, UserService userService,
                        AuthorRefreshService authorRefreshService, GameLookupService gameLookupService,
                        MediaSourceSyncService mediaSourceSyncService, ThirdPartyRateLimitService rateLimitService,
                        ContentUsageService contentUsageService, MediaItemService mediaItemService,
                        List<ThirdPartyApi> apis) {
        this.internalService = internalService;
        this.contentJobService = contentJobService;
        this.contentUploadService = contentUploadService;
        this.userService = userService;
        this.authorRefreshService = authorRefreshService;
        this.gameLookupService = gameLookupService;
        this.mediaSourceSyncService = mediaSourceSyncService;
        this.rateLimitService = rateLimitService;
        this.contentTotals = new Memo<>(contentUsageService::totals, STORAGE_TOTALS_TTL);
        this.mediaTotals = new Memo<>(mediaItemService::storageTotals, STORAGE_TOTALS_TTL);
        this.apis = apis;
    }

    @Override
    public void bindTo(@NonNull MeterRegistry registry) {
        for (ItemLifecycleState state : ItemLifecycleState.values()) {
            Gauge.builder("workshop.items", () -> internalService.countByLifecycleState(state))
                    .description("Items (shared identities) per lifecycle state")
                    .tag("state", state.name())
                    .register(registry);
        }
        for (ContentJobStatus status : JOB_STATUSES) {
            Gauge.builder("workshop.content.jobs.current", () -> contentJobService.countByStatus(status))
                    .description("Content jobs waiting, running or failed")
                    .tag("status", status.name())
                    .register(registry);
        }
        Gauge.builder("workshop.content.uploads.open", contentUploadService::countOpen)
                .description("Backup uploads in progress")
                .register(registry);
        Gauge.builder("workshop.users", userService::count)
                .description("User accounts")
                .register(registry);
        Gauge.builder("workshop.authors.queued", authorRefreshService::countQueued)
                .description("Authors waiting for a refresh from their modspace")
                .register(registry);
        Gauge.builder("workshop.games.queued", gameLookupService::countQueued)
                .description("Games whose name is still being looked up")
                .register(registry);
        Gauge.builder("workshop.media.syncs.given_up", mediaSourceSyncService::countGivenUp)
                .description("Copies of modspace media that failed too often")
                .register(registry);
        bindStorage(registry);
        for (ThirdPartyApi api : apis) {
            bindQuota(registry, api);
        }
    }

    private void bindStorage(MeterRegistry registry) {
        storageGauge(registry, "shared_backups", () -> contentTotals.get().sharedBytes());
        storageGauge(registry, "uploads", () -> contentTotals.get().uploadBytes());
        storageGauge(registry, "source_media", () -> mediaTotals.get().sourceBytes());
        storageGauge(registry, "own_media", () -> mediaTotals.get().ownBytes());
    }

    private void storageGauge(MeterRegistry registry, String kind, Supplier<Number> bytes) {
        Gauge.builder("workshop.storage", bytes)
                .description("Bytes stored in object storage per kind")
                .baseUnit("bytes")
                .tag("kind", kind)
                .register(registry);
    }

    private void bindQuota(MeterRegistry registry, ThirdPartyApi api) {
        Gauge.builder(
                        "workshop.ratelimit.tokens", () -> {
                            Long available = rateLimitService.getBucketStatus(api).availableTokens();
                            return available == null ? Double.NaN : available;
                        }
                )
                .description("Calls left in the current quota window of an external API")
                .tag("api", api.getBeanName())
                .register(registry);
        Gauge.builder("workshop.ratelimit.capacity", () -> api.getProfile().quotaProfile().maxRequests())
                .description("Calls allowed per quota window")
                .tag("api", api.getBeanName())
                .register(registry);
        Gauge.builder("workshop.ratelimit.reserved", () -> api.getProfile().quotaProfile().reservedForInteractive())
                .description("Calls scheduled jobs leave for users and admins")
                .tag("api", api.getBeanName())
                .register(registry);
    }

    private static final class Memo<T> {
        private final Supplier<T> source;
        private final long ttlNanos;
        private T value;
        private long readAt;

        private Memo(Supplier<T> source, Duration ttl) {
            this.source = source;
            this.ttlNanos = ttl.toNanos();
        }

        private synchronized T get() {
            long now = System.nanoTime();
            if (value == null || now - readAt > ttlNanos) {
                value = source.get();
                readAt = now;
            }
            return value;
        }
    }
}
