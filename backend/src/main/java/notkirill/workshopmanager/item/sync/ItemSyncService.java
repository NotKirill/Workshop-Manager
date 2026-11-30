package notkirill.workshopmanager.item.sync;

import io.micrometer.core.instrument.MeterRegistry;
import notkirill.workshopmanager.content.job.ContentJobService;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.item.shared.ItemMetadataInternal;
import notkirill.workshopmanager.modspace.ModspaceAdapter;
import notkirill.workshopmanager.modspace.ModspaceRegistry;
import notkirill.workshopmanager.modspace.ModspaceType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

@Service
public class ItemSyncService {
    private static final Logger log = LoggerFactory.getLogger(ItemSyncService.class);

    private final ItemInternalService internalService;
    private final PersonalItemService personalService;
    private final ModspaceRegistry modspaceRegistry;
    private final SourceFetchService sourceFetchService;
    private final ContentJobService contentJobService;
    private final ItemSyncProperties properties;
    private final Clock clock;
    private final MeterRegistry meterRegistry;

    @Autowired
    public ItemSyncService(ItemInternalService internalService, PersonalItemService personalService,
                           ModspaceRegistry modspaceRegistry, SourceFetchService sourceFetchService,
                           ContentJobService contentJobService, ItemSyncProperties properties, Clock clock,
                           MeterRegistry meterRegistry) {
        this.internalService = internalService;
        this.personalService = personalService;
        this.modspaceRegistry = modspaceRegistry;
        this.sourceFetchService = sourceFetchService;
        this.contentJobService = contentJobService;
        this.properties = properties;
        this.clock = clock;
        this.meterRegistry = meterRegistry;
    }

    public SyncReport syncStale() {
        OffsetDateTime syncedBefore = OffsetDateTime.now(clock).minus(properties.staleAfter());
        return syncEach("Scheduled sync", modspace -> Batch.of(
                internalService.findSyncCandidates(modspace, syncedBefore, properties.batchSize())));
    }

    public SyncReport syncRequested() {
        OffsetDateTime startedAt = OffsetDateTime.now(clock);
        return syncEach("Requested sync", modspace -> {
            List<ItemMetadataInternal> requested = internalService.findSyncRequests(modspace, properties.batchSize());
            return new Batch(requested, () -> internalService.clearSyncRequests(
                    requested.stream().map(ItemMetadataInternal::getId).toList(), startedAt));
        });
    }

    private SyncReport syncEach(String label, Function<ModspaceType, Batch> candidates) {
        int synced = 0;
        int unavailable = 0;
        int backups = 0;
        for (ModspaceAdapter adapter : modspaceRegistry.all()) {
            if (adapter.type() == ModspaceType.LOCAL) {
                continue;
            }
            Batch batch = candidates.apply(adapter.type());
            List<String> ids = batch.items().stream().map(ItemMetadataInternal::getOriginalId).toList();
            if (ids.isEmpty()) {
                continue;
            }
            try {
                for (SyncOutcome outcome : sync(adapter.type(), ids)) {
                    if (outcome.status() == SyncStatus.UNAVAILABLE) {
                        unavailable++;
                    } else {
                        synced++;
                    }
                    if (outcome.sourceChanged()) {
                        backups++;
                    }
                }
                batch.afterSync().run();
            } catch (RuntimeException e) {
                log.warn("{} with {} failed: {}", label, adapter.type(), e.getMessage());
            }
        }
        return new SyncReport(synced, unavailable, backups);
    }

    public List<SyncOutcome> sync(ModspaceType modspace, Collection<String> originalIds) {
        List<SyncOutcome> outcomes = sourceFetchService.sync(modspace, originalIds);
        for (SyncOutcome outcome : outcomes) {
            countSync(modspace, outcome.status().name());
            if (outcome.sourceChanged()) {
                meterRegistry.counter("workshop.items.source_changes", "modspace", modspace.name()).increment();
                if (personalService.hasAutoBackupUsers(outcome.internalId())) {
                    contentJobService.requestAutomaticBackup(outcome.internalId(), null);
                }
            }
            if (outcome.dependenciesChanged()) {
                personalService.requestDependencyReview(outcome.internalId());
            }
        }
        return outcomes;
    }

    private void countSync(ModspaceType modspace, String outcome) {
        meterRegistry.counter("workshop.items.syncs", "modspace", modspace.name(), "outcome", outcome).increment();
    }

    public record SyncReport(int synced, int unavailable, int backupsQueued) {
    }

    private record Batch(List<ItemMetadataInternal> items, Runnable afterSync) {
        private static Batch of(List<ItemMetadataInternal> items) {
            return new Batch(items, () -> {
            });
        }
    }
}
