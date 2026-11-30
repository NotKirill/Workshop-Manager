package notkirill.workshopmanager.item.library;

import notkirill.workshopmanager.content.ContentService;
import notkirill.workshopmanager.content.job.ContentJobService;
import notkirill.workshopmanager.content.orphan.ContentOrphanService;
import notkirill.workshopmanager.content.revision.ContentDownloadService;
import notkirill.workshopmanager.content.revision.ContentRevisionService;
import notkirill.workshopmanager.content.upload.ContentUpload;
import notkirill.workshopmanager.content.upload.ContentUploadService;
import notkirill.workshopmanager.content.usage.ContentQuotaService;
import notkirill.workshopmanager.exception.BadRequestException;
import notkirill.workshopmanager.exception.ForbiddenException;
import notkirill.workshopmanager.item.personal.ItemMetadataPersonal;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.item.shared.ItemMetadataInternal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Service
public class ItemContentService {
    private final PersonalItemService personalService;
    private final ItemInternalService internalService;
    private final ContentService contentService;
    private final ContentJobService contentJobService;
    private final ContentRevisionService contentRevisionService;
    private final ContentDownloadService contentDownloadService;
    private final ContentUploadService contentUploadService;
    private final ContentQuotaService quotaService;
    private final ContentOrphanService orphanService;

    @Autowired
    public ItemContentService(PersonalItemService personalService, ItemInternalService internalService,
                              ContentService contentService, ContentJobService contentJobService,
                              ContentRevisionService contentRevisionService,
                              ContentDownloadService contentDownloadService,
                              ContentUploadService contentUploadService, ContentQuotaService quotaService,
                              ContentOrphanService orphanService) {
        this.personalService = personalService;
        this.internalService = internalService;
        this.contentService = contentService;
        this.contentJobService = contentJobService;
        this.contentRevisionService = contentRevisionService;
        this.contentDownloadService = contentDownloadService;
        this.contentUploadService = contentUploadService;
        this.quotaService = quotaService;
        this.orphanService = orphanService;
    }

    public int requestBackup(long userId, Collection<Long> personalIds) {
        List<ItemMetadataPersonal> personals = personalService.requireOwnedAll(userId, personalIds);
        Map<Long, ItemMetadataInternal> internals = internalService.findAll(
                personals.stream().map(ItemMetadataPersonal::getInternalMetadataId).toList());
        List<ItemMetadataPersonal> backedUp = personals.stream()
                .filter(personal -> supportsBackup(internals.get(personal.getInternalMetadataId())))
                .toList();
        if (!backedUp.isEmpty()) {
            quotaService.requireUnderQuota(userId);
        }
        backedUp.forEach(personal -> personal.setKeepBackups(true));
        personalService.saveAll(backedUp);
        for (ItemMetadataPersonal personal : backedUp) {
            orphanService.revive(personal.getInternalMetadataId());
            contentJobService.requestBackup(personal.getInternalMetadataId(), userId);
        }
        int requested = backedUp.size();
        if (requested == 0 && personals.size() == 1) {
            throw new BadRequestException(
                    "BACKUP_NOT_SUPPORTED",
                    "Local items are backed up by uploading files, collections have no files"
            );
        }
        return requested;
    }

    public void setKeepBackups(long userId, long personalId, boolean keepBackups) {
        ItemMetadataPersonal personal = personalService.requireOwned(userId, personalId);
        if (keepBackups == personal.isKeepBackups()) {
            return;
        }
        if (keepBackups) {
            quotaService.requireUnderQuota(userId);
        }
        personal.setKeepBackups(keepBackups);
        personalService.save(personal);
        if (keepBackups) {
            orphanService.revive(personal.getInternalMetadataId());
        } else {
            orphanService.onDropped(personal.getInternalMetadataId(), userId);
        }
    }

    public ContentService.Summary getSummary(long userId, long personalId) {
        long internalId = personalService.requireOwned(userId, personalId).getInternalMetadataId();
        return contentService.getSummary(internalId, userId);
    }

    public ContentUpload startUpload(long userId, long personalId, String fileName, long size) {
        long internalId = personalService.requireOwned(userId, personalId).getInternalMetadataId();
        return contentUploadService.start(userId, internalId, fileName, size);
    }

    public ContentUpload getUpload(long userId, long personalId, long uploadId) {
        long internalId = personalService.requireOwned(userId, personalId).getInternalMetadataId();
        return contentUploadService.require(userId, internalId, uploadId);
    }

    public ContentUploadService.UploadProgress appendUpload(long userId, long personalId, long uploadId, long offset,
                                                            long length, InputStream body) {
        long internalId = personalService.requireOwned(userId, personalId).getInternalMetadataId();
        return contentUploadService.append(userId, internalId, uploadId, offset, length, body);
    }

    public void cancelUpload(long userId, long personalId, long uploadId) {
        long internalId = personalService.requireOwned(userId, personalId).getInternalMetadataId();
        contentUploadService.cancel(userId, internalId, uploadId);
    }

    public void deleteAll(long userId, long personalId, boolean canManageContent) {
        ItemMetadataPersonal personal = personalService.requireOwned(userId, personalId);
        requireSharedContentControl(personal, canManageContent);
        contentJobService.requestDeleteAll(personal.getInternalMetadataId(), userId);
    }

    public void deleteRevision(long userId, long personalId, long revision, boolean canManageContent) {
        ItemMetadataPersonal personal = personalService.requireOwned(userId, personalId);
        contentService.requestDeleteRevision(
                personal.getInternalMetadataId(), revision, userId,
                controlsSharedContent(personal, canManageContent)
        );
    }

    public void setMaxRevisions(long userId, long personalId, short maxRevisions, boolean canManageContent) {
        ItemMetadataPersonal personal = personalService.requireOwned(userId, personalId);
        requireSharedContentControl(personal, canManageContent);
        contentRevisionService.setMaxRevisions(personal.getInternalMetadataId(), maxRevisions);
    }

    public ContentDownloadService.DownloadLink createDownloadLink(long userId, long personalId, long revision) {
        ItemMetadataPersonal personal = personalService.requireOwned(userId, personalId);
        return contentDownloadService.createDownloadLink(personal.getInternalMetadataId(), revision, userId);
    }

    private boolean controlsSharedContent(ItemMetadataPersonal personal, boolean canManageContent) {
        return canManageContent || personalService.isOnlyUser(personal.getInternalMetadataId());
    }

    private void requireSharedContentControl(ItemMetadataPersonal personal, boolean canManageContent) {
        if (!controlsSharedContent(personal, canManageContent)) {
            throw new ForbiddenException(
                    "CONTENT_SHARED",
                    "Other users rely on these backups; only content managers can change them"
            );
        }
    }

    private boolean supportsBackup(ItemMetadataInternal internal) {
        return internal != null && internalService.supportsBackup(internal);
    }
}
