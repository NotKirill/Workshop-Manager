package notkirill.workshopmanager.content.orphan;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import notkirill.workshopmanager.content.job.ContentJobService;
import notkirill.workshopmanager.content.revision.ContentRevisionService;
import notkirill.workshopmanager.item.enums.ItemLifecycleState;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ContentOrphanService {
    private final ContentOrphanRepository repository;
    private final ContentRevisionService revisionService;
    private final ContentJobService jobService;
    private final PersonalItemService personalService;
    private final ItemInternalService internalService;
    private final ContentOrphanProperties properties;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final Counter orphanedCounter;
    private final Counter revivedCounter;
    private final Counter deletedCounter;

    @Autowired
    public ContentOrphanService(ContentOrphanRepository repository, ContentRevisionService revisionService,
                                ContentJobService jobService, PersonalItemService personalService,
                                ItemInternalService internalService, ContentOrphanProperties properties,
                                PlatformTransactionManager transactionManager,
                                Clock clock, MeterRegistry meterRegistry) {
        this.repository = repository;
        this.revisionService = revisionService;
        this.jobService = jobService;
        this.personalService = personalService;
        this.internalService = internalService;
        this.properties = properties;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.clock = clock;
        this.orphanedCounter = orphanCounter(meterRegistry, "ORPHANED");
        this.revivedCounter = orphanCounter(meterRegistry, "REVIVED");
        this.deletedCounter = orphanCounter(meterRegistry, "DELETED");
    }

    public OrphanReport run() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        Marks marks = transactionTemplate.execute(status -> updateMarks(now));
        OrphanReport report = transactionTemplate.execute(status -> deleteExpired(now, marks));
        orphanedCounter.increment(report.marked());
        revivedCounter.increment(report.revived());
        deletedCounter.increment(report.deletedItems());
        return report;
    }

    @Transactional(readOnly = true)
    public long countOrphaned() {
        return repository.count();
    }

    public long gracePeriodDays() {
        return properties.gracePeriod().toDays();
    }

    @Transactional
    public void onDropped(long internalId, long userId) {
        if (!personalService.findKeeperIds(internalId).isEmpty()
                || revisionService.sharedRevisionNumbers(internalId).isEmpty()) {
            return;
        }
        ContentOrphan orphan = repository.findById(internalId)
                .orElseGet(() -> new ContentOrphan(internalId, OffsetDateTime.now(clock)));
        orphan.setDroppedByUserId(userId);
        repository.save(orphan);
    }

    @Transactional(readOnly = true)
    public List<Long> droppedBy(long userId) {
        return repository.findByDroppedByUserId(userId).stream().map(ContentOrphan::getInternalMetadataId).toList();
    }

    @Transactional(readOnly = true)
    public Map<Long, List<Long>> droppedPerUser() {
        return repository.findByDroppedByUserIdIsNotNull().stream()
                .collect(Collectors.groupingBy(ContentOrphan::getDroppedByUserId,
                                               Collectors.mapping(ContentOrphan::getInternalMetadataId,
                                                                  Collectors.toList())));
    }

    @Transactional
    public void revive(long internalId) {
        repository.deleteById(internalId);
    }

    private Marks updateMarks(OffsetDateTime now) {
        Set<Long> withBackups = revisionService.internalIdsWithSharedRevisions();
        Set<Long> kept = personalService.findKept(withBackups);
        Set<Long> marked = new HashSet<>();
        int revived = 0;
        for (ContentOrphan orphan : repository.findAll()) {
            long internalId = orphan.getInternalMetadataId();
            if (kept.contains(internalId) || !withBackups.contains(internalId)) {
                repository.delete(orphan);
                revived += kept.contains(internalId) ? 1 : 0;
            } else {
                marked.add(internalId);
            }
        }
        Set<Long> unkept = new HashSet<>(withBackups);
        unkept.removeAll(kept);
        unkept.removeAll(marked);
        List<ContentOrphan> created = internalService.findAll(unkept).values().stream()
                .filter(internal -> internal.getLifecycleState() == ItemLifecycleState.ACTIVE)
                .map(internal -> new ContentOrphan(internal.getId(), now))
                .toList();
        repository.saveAll(created);
        return new Marks(created.size(), revived);
    }

    private OrphanReport deleteExpired(OffsetDateTime now, Marks marks) {
        int revivedNow = marks.revived();
        int items = 0;
        int revisions = 0;
        for (ContentOrphan orphan : repository.claimExpired(now.minus(properties.gracePeriod()),
                                                            properties.batchSize())) {
            long internalId = orphan.getInternalMetadataId();
            repository.delete(orphan);
            if (!personalService.findKeeperIds(internalId).isEmpty()) {
                revivedNow++;
                continue;
            }
            List<Long> shared = revisionService.sharedRevisionNumbers(internalId);
            shared.forEach(revision -> jobService.requestDeleteRevision(internalId, revision, null));
            revisions += shared.size();
            items++;
        }
        return new OrphanReport(marks.created(), revivedNow, items, revisions);
    }

    private static Counter orphanCounter(MeterRegistry meterRegistry, String outcome) {
        return Counter.builder("workshop.content.orphans")
                .description("Items whose shared backups nobody keeps, by outcome")
                .tag("outcome", outcome)
                .register(meterRegistry);
    }

    private record Marks(int created, int revived) {
    }

    public record OrphanReport(int marked, int revived, int deletedItems, int deletedRevisions) {
    }
}
