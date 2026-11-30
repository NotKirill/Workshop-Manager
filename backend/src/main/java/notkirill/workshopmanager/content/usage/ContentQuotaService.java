package notkirill.workshopmanager.content.usage;

import jakarta.annotation.Nullable;
import notkirill.workshopmanager.content.ContentProperties;
import notkirill.workshopmanager.content.orphan.ContentOrphanService;
import notkirill.workshopmanager.content.revision.ItemContentRevisionRepository;
import notkirill.workshopmanager.content.upload.ContentUploadRepository;
import notkirill.workshopmanager.exception.BadRequestException;
import notkirill.workshopmanager.exception.ForbiddenException;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.media.MediaItemService;
import notkirill.workshopmanager.storage.UserBytes;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ContentQuotaService {
    private final ContentQuotaRepository quotaRepository;
    private final ItemContentRevisionRepository revisionRepository;
    private final ContentUploadRepository uploadRepository;
    private final PersonalItemService personalService;
    private final ContentOrphanService orphanService;
    private final ContentProperties properties;
    private final MediaItemService mediaItemService;

    @Autowired
    public ContentQuotaService(ContentQuotaRepository quotaRepository,
                               ItemContentRevisionRepository revisionRepository,
                               ContentUploadRepository uploadRepository, PersonalItemService personalService,
                               ContentOrphanService orphanService,
                               ContentProperties properties, MediaItemService mediaItemService) {
        this.quotaRepository = quotaRepository;
        this.revisionRepository = revisionRepository;
        this.uploadRepository = uploadRepository;
        this.personalService = personalService;
        this.orphanService = orphanService;
        this.properties = properties;
        this.mediaItemService = mediaItemService;
    }

    private static Map<Long, Long> sumPerUser(Map<Long, List<Long>> itemsPerUser, Map<Long, Long> sharedPerItem) {
        Map<Long, Long> result = new HashMap<>();
        itemsPerUser.forEach((userId, items) -> result.put(
                userId, items.stream().mapToLong(item -> sharedPerItem.getOrDefault(item, 0L)).sum()));
        return result;
    }

    @Transactional(readOnly = true)
    public Usage usage(long userId) {
        return new Usage(
                revisionRepository.sumUploadedBy(userId), sharedBytesOf(personalService.findKeptOf(userId)),
                sharedBytesOf(orphanService.droppedBy(userId)), mediaItemService.ownBytesOf(userId),
                quotaOf(userId)
        );
    }

    public long defaultQuota() {
        return properties.limits().defaultUserQuota().toBytes();
    }

    @Transactional(readOnly = true)
    public long quotaOf(long userId) {
        return quotaRepository.findById(userId).map(ContentQuota::getMaxBytes).orElse(defaultQuota());
    }

    @Transactional(readOnly = true)
    public boolean hasRoom(long userId, long extraBytes) {
        Usage usage = usage(userId);
        return usage.used() + uploadRepository.sumDeclaredSizes(userId) + extraBytes <= usage.quotaBytes();
    }

    @Transactional(readOnly = true)
    public boolean anyHasRoom(Collection<Long> userIds, long extraBytes) {
        return userIds.stream().anyMatch(userId -> hasRoom(userId, extraBytes));
    }

    @Transactional(readOnly = true)
    public void requireUnderQuota(long userId) {
        if (!hasRoom(userId, 1)) {
            throw new ForbiddenException("CONTENT_QUOTA_EXCEEDED", "Backup storage of the user is full");
        }
    }

    @Transactional(readOnly = true)
    public void requireRoom(long userId, long extraBytes) {
        if (!hasRoom(userId, extraBytes)) {
            throw new ForbiddenException("CONTENT_QUOTA_EXCEEDED", "Not enough storage left for this file");
        }
    }

    @Transactional(readOnly = true)
    public Map<Long, Usage> usagePerUser(Collection<Long> userIds) {
        Map<Long, Long> uploads = revisionRepository.sumUploadedPerUser().stream()
                .collect(Collectors.toMap(UserBytes::userId, UserBytes::bytes));
        Map<Long, Long> sharedPerItem = revisionRepository.sumSharedPerItem().stream()
                .collect(Collectors.toMap(ItemBytes::internalId, ItemBytes::bytes));
        Map<Long, Long> kept = sumPerUser(personalService.findKeptPerUser(), sharedPerItem);
        Map<Long, Long> dropped = sumPerUser(orphanService.droppedPerUser(), sharedPerItem);
        Map<Long, Long> media = mediaItemService.ownBytesPerUser();
        Map<Long, Long> quotas = customQuotas();
        Map<Long, Usage> result = new HashMap<>();
        for (Long userId : userIds) {
            result.put(
                    userId, new Usage(
                            uploads.getOrDefault(userId, 0L), kept.getOrDefault(userId, 0L),
                            dropped.getOrDefault(userId, 0L), media.getOrDefault(userId, 0L),
                            quotas.getOrDefault(userId, defaultQuota())
                    )
            );
        }
        return result;
    }

    private long sharedBytesOf(List<Long> internalIds) {
        return internalIds.isEmpty() ? 0 : revisionRepository.sumSharedOf(internalIds);
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> customQuotas() {
        return quotaRepository.findAll().stream()
                .collect(Collectors.toMap(ContentQuota::getUserId, ContentQuota::getMaxBytes));
    }

    @Transactional
    public void setQuota(long userId, @Nullable Long maxBytes) {
        if (maxBytes == null) {
            quotaRepository.deleteById(userId);
            return;
        }
        if (maxBytes < 0) {
            throw new BadRequestException("INVALID_QUOTA", "Quota cannot be negative");
        }
        ContentQuota quota = quotaRepository.findById(userId).orElseGet(() -> new ContentQuota(userId, maxBytes));
        quota.setMaxBytes(maxBytes);
        quotaRepository.save(quota);
    }

    @Transactional
    public void deleteQuotaOf(long userId) {
        quotaRepository.deleteById(userId);
    }

    public record Usage(long uploadBytes, long keptBytes, long droppedBytes, long mediaBytes, long quotaBytes) {
        public long used() {
            return uploadBytes + keptBytes + droppedBytes + mediaBytes;
        }
    }
}
