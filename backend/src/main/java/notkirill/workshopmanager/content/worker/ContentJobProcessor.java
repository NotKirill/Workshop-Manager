package notkirill.workshopmanager.content.worker;

import notkirill.workshopmanager.common.Directories;
import notkirill.workshopmanager.content.ContentProperties;
import notkirill.workshopmanager.content.fetch.ContentFetchException;
import notkirill.workshopmanager.content.fetch.ContentFetcher;
import notkirill.workshopmanager.content.fetch.FetchedContent;
import notkirill.workshopmanager.content.job.ContentJob;
import notkirill.workshopmanager.content.job.ContentJobError;
import notkirill.workshopmanager.content.job.ContentJobService;
import notkirill.workshopmanager.content.job.ContentJobStatus;
import notkirill.workshopmanager.content.revision.ContentRevisionService;
import notkirill.workshopmanager.content.usage.ContentQuotaService;
import notkirill.workshopmanager.item.enums.ItemLifecycleState;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.item.shared.ItemMetadataInternal;
import notkirill.workshopmanager.item.shared.ItemMetadataProjection;
import notkirill.workshopmanager.item.shared.ItemProjectionService;
import notkirill.workshopmanager.modspace.ModspaceType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

@Service
public class ContentJobProcessor {
    private static final String WORK_DIR_PREFIX = "job-";

    private final ContentJobService jobService;
    private final ContentRevisionService revisionService;
    private final ItemInternalService internalService;
    private final PersonalItemService personalService;
    private final ItemProjectionService projectionService;
    private final ContentQuotaService quotaService;
    private final ContentProperties properties;
    private final Map<ModspaceType, ContentFetcher> fetchers;

    @Autowired
    public ContentJobProcessor(ContentJobService jobService, ContentRevisionService revisionService,
                               ItemInternalService internalService, PersonalItemService personalService,
                               ItemProjectionService projectionService, ContentQuotaService quotaService,
                               ContentProperties properties, List<ContentFetcher> fetchers) {
        this.jobService = jobService;
        this.revisionService = revisionService;
        this.internalService = internalService;
        this.personalService = personalService;
        this.projectionService = projectionService;
        this.quotaService = quotaService;
        this.properties = properties;
        Map<ModspaceType, ContentFetcher> map = new EnumMap<>(ModspaceType.class);
        fetchers.forEach(fetcher -> map.put(fetcher.type(), fetcher));
        this.fetchers = map;
    }

    public boolean canFetch(ModspaceType modspace) {
        ContentFetcher fetcher = fetchers.get(modspace);
        return fetcher != null && fetcher.isAvailable();
    }

    public int processDueJobs() {
        int processed = 0;
        while (processed < properties.jobs().batchSize()) {
            Optional<ContentJob> job = jobService.claimNext();
            if (job.isEmpty()) {
                break;
            }
            processed++;
            if (!execute(job.get())) {
                break;
            }
        }
        return processed;
    }

    private boolean execute(ContentJob job) {
        try {
            JobResult result = switch (job.getType()) {
                case BACKUP -> runBackup(job);
                case DELETE_REVISION -> {
                    revisionService.deleteRevisionNow(job.getInternalMetadataId(), job.getRevision());
                    yield JobResult.done("Deleted revision " + job.getRevision());
                }
                case DELETE_ALL -> {
                    revisionService.deleteRevisionsNow(job.getInternalMetadataId());
                    yield JobResult.done("Deleted all revisions");
                }
            };
            jobService.complete(job.getId(), result.status(), result.note());
        } catch (RuntimeException e) {
            if (Thread.interrupted()) {
                jobService.requeue(job.getId(), "Interrupted by shutdown");
                return false;
            }
            if (e instanceof ContentFetchException fetchException) {
                jobService.fail(job, e, fetchException.getError(), fetchException.isRetryable());
            } else {
                jobService.fail(job, e, ContentJobError.INTERNAL_ERROR, true);
            }
        }

        return !Thread.interrupted();
    }

    public int deleteLeftovers() {
        Instant before = Instant.now().minus(properties.jobs().runningTimeout());
        int deleted = Directories.deleteOlderThan(properties.tempDir(), WORK_DIR_PREFIX, before);
        for (ContentFetcher fetcher : fetchers.values()) {
            deleted += fetcher.deleteLeftovers(WORK_DIR_PREFIX, before);
        }
        return deleted;
    }

    private JobResult runBackup(ContentJob job) {
        Optional<ItemMetadataInternal> internal = internalService.find(job.getInternalMetadataId());
        if (internal.isEmpty() || internal.get().getLifecycleState() != ItemLifecycleState.ACTIVE) {
            return JobResult.cancelled("Item is not active");
        }
        if (!internalService.supportsBackup(internal.get())) {
            return JobResult.cancelled("Local items are backed up by uploading files, collections have no files");
        }
        if (job.getRequestedByUserId() == null && !properties.autoBackupEnabled()) {
            return JobResult.cancelled("Automatic backups are turned off");
        }
        if (job.getRequestedByUserId() == null && !personalService.hasAutoBackupUsers(internal.get().getId())) {
            return JobResult.cancelled("Nobody wants automatic backups of this item");
        }
        List<Long> keepers = personalService.findKeeperIds(internal.get().getId());
        if (keepers.isEmpty()) {
            return JobResult.cancelled("Nobody keeps backups of this item");
        }
        ContentFetcher fetcher = fetchers.get(internal.get().getSourceModspace());
        if (fetcher == null || !fetcher.isAvailable()) {
            throw new ContentFetchException(
                    ContentJobError.DOWNLOAD_UNAVAILABLE, "Content download for "
                    + internal.get().getSourceModspace() + " is not available", false
            );
        }

        Optional<String> sourceVersion = Optional.ofNullable(internal.get().getTimeUpdated())
                .map(time -> String.valueOf(time.toEpochSecond()));
        Optional<String> latestStored = revisionService.getLatestSourceVersion(internal.get().getId());
        if (sourceVersion.isPresent() && sourceVersion.equals(latestStored)) {
            return JobResult.done("Up to date (source version " + sourceVersion.get() + ")");
        }

        long sourceSize = projectionService.find(internal.get().getId())
                .map(ItemMetadataProjection::getFileSize).orElse(0L);
        checkStorage(internal.get().getId(), keepers, sourceSize);

        Path workDir = properties.tempDir().resolve(WORK_DIR_PREFIX + job.getId() + "-" + UUID.randomUUID());
        try {
            Files.createDirectories(workDir);
            FetchedContent fetched = fetcher.fetch(internal.get().getOriginalId(), workDir);
            checkStorage(internal.get().getId(), keepers, Files.size(fetched.file()));
            revisionService.storeRevision(
                    internal.get().getId(), fetched.file(), fetched.fileName(),
                    sourceVersion.orElse(null), null
            );
            return JobResult.done("Stored new revision");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            Directories.deleteRecursively(workDir);
        }
    }

    private void checkStorage(long internalId, List<Long> keepers, long size) {
        long maxSize = properties.limits().maxBackupSize().toBytes();
        if (size > maxSize) {
            throw new ContentFetchException(
                    ContentJobError.BACKUP_TOO_LARGE,
                    "Backup of " + size + " bytes is larger than the limit of " + maxSize + " bytes", false
            );
        }
        long added = size - revisionService.bytesFreedByNextSharedBackup(internalId);
        if (!quotaService.anyHasRoom(keepers, Math.max(0, added))) {
            throw new ContentFetchException(
                    ContentJobError.QUOTA_EXCEEDED, "Backup storage of every user keeping the item is full", false
            );
        }
    }

    private record JobResult(ContentJobStatus status, String note) {
        static JobResult done(String note) {
            return new JobResult(ContentJobStatus.SUCCEEDED, note);
        }

        static JobResult cancelled(String reason) {
            return new JobResult(ContentJobStatus.CANCELLED, reason);
        }
    }
}
