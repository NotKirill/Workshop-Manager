package notkirill.workshopmanager.content;

import jakarta.annotation.Nullable;
import notkirill.workshopmanager.content.models.ItemContentRevision;
import notkirill.workshopmanager.content.models.ItemBytes;
import notkirill.workshopmanager.content.repositories.ItemContentRevisionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ContentStorageService {
    private final ItemContentRevisionRepository revisionRepository;
    private final ContentRevisionService revisionService;
    private final ContentJobService jobService;

    @Autowired
    public ContentStorageService(ItemContentRevisionRepository revisionRepository,
                                 ContentRevisionService revisionService, ContentJobService jobService) {
        this.revisionRepository = revisionRepository;
        this.revisionService = revisionService;
        this.jobService = jobService;
    }

    @Transactional(readOnly = true)
    public Totals totals() {
        return new Totals(revisionRepository.sumShared(), revisionRepository.sumUploads());
    }

    @Transactional(readOnly = true)
    public List<ItemBytes> biggestItems(int limit) {
        return revisionRepository.sumPerItem(PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public List<ItemBytes> perItem() {
        return revisionRepository.sumPerItem(Pageable.unpaged());
    }

    @Transactional(readOnly = true)
    public CleanupResult preview(CleanupFilter filter) {
        return summarize(find(filter));
    }

    @Transactional
    public CleanupResult queueDeletion(CleanupFilter filter, long requestedByUserId) {
        List<Match> matches = find(filter);
        for (Match match : matches) {
            jobService.requestDeleteRevision(match.internalId(), match.revision().getRevision(), requestedByUserId);
        }
        return summarize(matches);
    }

    private List<Match> find(CleanupFilter filter) {
        Specification<ItemContentRevision> specification = filter.uploads()
                ? (root, query, cb) -> cb.isNotNull(root.get("uploadedByUserId"))
                : (root, query, cb) -> cb.isNull(root.get("uploadedByUserId"));
        Map<Long, Long> internalByContent = new HashMap<>();
        if (filter.internalIds() != null) {
            revisionService.findContents(filter.internalIds())
                    .forEach(content -> internalByContent.put(content.getId(), content.getInternalMetadataId()));
            if (internalByContent.isEmpty()) {
                return List.of();
            }
            Set<Long> contentIds = internalByContent.keySet();
            specification = specification.and((root, query, cb) -> root.get("itemContentId").in(contentIds));
        }
        if (filter.userId() != null) {
            specification = specification.and(
                    (root, query, cb) -> cb.equal(root.get("uploadedByUserId"), filter.userId()));
        }
        if (filter.createdBefore() != null) {
            specification = specification.and(
                    (root, query, cb) -> cb.lessThan(root.get("timeCreated"), filter.createdBefore()));
        }
        if (filter.largerThan() != null) {
            specification = specification.and(
                    (root, query, cb) -> cb.greaterThan(root.get("fileSize"), filter.largerThan()));
        }
        List<ItemContentRevision> revisions = revisionRepository.findAll(specification);
        if (filter.internalIds() == null) {
            revisionService.findContentsById(revisions.stream().map(ItemContentRevision::getItemContentId)
                                                     .collect(Collectors.toSet()))
                    .forEach(content -> internalByContent.put(content.getId(), content.getInternalMetadataId()));
        }
        List<Match> matches = revisions.stream()
                .map(revision -> new Match(internalByContent.get(revision.getItemContentId()), revision))
                .filter(match -> !filter.excludedInternalIds().contains(match.internalId()))
                .toList();
        return filter.keepLatest() == null ? matches : withoutNewest(matches, filter.keepLatest());
    }

    private static List<Match> withoutNewest(List<Match> matches, int keepLatest) {
        Map<RotationGroup, List<Match>> groups = matches.stream().collect(Collectors.groupingBy(
                match -> new RotationGroup(match.internalId(), match.revision().getUploadedByUserId())));
        List<Match> result = new ArrayList<>();
        for (List<Match> group : groups.values()) {
            group.stream()
                    .sorted(Comparator.comparingLong((Match match) -> match.revision().getRevision()).reversed())
                    .skip(keepLatest)
                    .forEach(result::add);
        }
        return result;
    }

    private static CleanupResult summarize(List<Match> matches) {
        Set<Long> items = new HashSet<>();
        long bytes = 0;
        for (Match match : matches) {
            items.add(match.internalId());
            bytes += match.revision().getFileSize();
        }
        return new CleanupResult(matches.size(), items.size(), bytes);
    }

    private record Match(long internalId, ItemContentRevision revision) {
    }

    private record RotationGroup(long internalId, @Nullable Long uploadedBy) {
    }

    public record Totals(long sharedBytes, long uploadBytes) {
    }

    /**
     * {@code uploads}: users' uploads instead of shared backups. Null values match everything;
     * {@code internalIds} limits to these items, {@code excludedInternalIds} leaves these out (e.g. kept items);
     * {@code keepLatest} spares the newest N matching revisions per item (per uploader for uploads).
     */
    public record CleanupFilter(boolean uploads, @Nullable Set<Long> internalIds, Set<Long> excludedInternalIds,
                                @Nullable Long userId, @Nullable OffsetDateTime createdBefore,
                                @Nullable Long largerThan, @Nullable Integer keepLatest) {
    }

    public record CleanupResult(int revisions, int items, long bytes) {
    }
}
