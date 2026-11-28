package notkirill.workshopmanager.maintenance.storage;

import notkirill.workshopmanager.content.ContentProperties;
import notkirill.workshopmanager.content.ContentQuotaService;
import notkirill.workshopmanager.content.ContentRevisionService;
import notkirill.workshopmanager.content.ContentStorageService;
import notkirill.workshopmanager.content.models.ItemBytes;
import notkirill.workshopmanager.content.orphan.ContentOrphanService;
import notkirill.workshopmanager.game.GameService;
import notkirill.workshopmanager.item.personal.ItemUserCounts;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.item.shared.ItemMetadataInternal;
import notkirill.workshopmanager.item.shared.ItemMetadataProjection;
import notkirill.workshopmanager.item.shared.ItemProjectionService;
import notkirill.workshopmanager.media.MediaItemService;
import notkirill.workshopmanager.user.User;
import notkirill.workshopmanager.user.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class StorageAdminWebService {
    private static final int ITEM_LIMIT = 50;

    private final ContentStorageService storageService;
    private final ContentQuotaService quotaService;
    private final MediaItemService mediaItemService;
    private final UserService userService;
    private final ItemInternalService internalService;
    private final ItemProjectionService projectionService;
    private final PersonalItemService personalService;
    private final GameService gameService;
    private final ContentProperties contentProperties;
    private final ContentOrphanService orphanService;
    private final ContentRevisionService revisionService;
    private final Clock clock;

    @Autowired
    public StorageAdminWebService(ContentStorageService storageService, ContentQuotaService quotaService,
                                  MediaItemService mediaItemService, UserService userService,
                                  ItemInternalService internalService, ItemProjectionService projectionService,
                                  PersonalItemService personalService, GameService gameService,
                                  ContentProperties contentProperties, ContentOrphanService orphanService,
                                  ContentRevisionService revisionService, Clock clock) {
        this.storageService = storageService;
        this.quotaService = quotaService;
        this.mediaItemService = mediaItemService;
        this.userService = userService;
        this.internalService = internalService;
        this.projectionService = projectionService;
        this.personalService = personalService;
        this.gameService = gameService;
        this.contentProperties = contentProperties;
        this.orphanService = orphanService;
        this.revisionService = revisionService;
        this.clock = clock;
    }

    public StorageOverviewResponse overview() {
        ContentStorageService.Totals content = storageService.totals();
        MediaItemService.StorageTotals media = mediaItemService.storageTotals();
        return new StorageOverviewResponse(
                content.sharedBytes(), content.uploadBytes(), media.sourceBytes(), media.ownBytes(),
                quotaService.defaultQuota(), contentProperties.limits().maxBackupSize().toBytes(),
                contentProperties.autoBackupEnabled(), orphanService.countOrphaned(), orphanService.gracePeriodDays()
        );
    }

    public List<UserStorageResponse> users() {
        List<User> users = userService.getAll();
        Map<Long, ContentQuotaService.Usage> usage = quotaService.usagePerUser(
                users.stream().map(User::getId).toList());
        Map<Long, Long> customQuotas = quotaService.customQuotas();
        Map<Long, Long> media = mediaItemService.ownBytesPerUser();
        return users.stream()
                .map(user -> {
                    ContentQuotaService.Usage used = usage.get(user.getId());
                    return new UserStorageResponse(
                            user.getId(), user.getName(), used.uploadBytes(), used.keptBytes(), used.droppedBytes(),
                            media.getOrDefault(user.getId(), 0L), used.quotaBytes(),
                            customQuotas.containsKey(user.getId())
                    );
                })
                .sorted(Comparator.comparingLong(
                        (UserStorageResponse user) -> user.uploadBytes() + user.keptBytes() + user.droppedBytes())
                                .reversed())
                .toList();
    }

    public void setQuota(long userId, QuotaRequest request) {
        userService.require(userId);
        quotaService.setQuota(userId, request.maxBytes());
    }

    public List<ItemStorageResponse> biggestItems() {
        List<ItemBytes> items = storageService.biggestItems(ITEM_LIMIT);
        List<Long> ids = items.stream().map(ItemBytes::internalId).toList();
        Map<Long, ItemMetadataInternal> internals = internalService.findAll(ids);
        Map<Long, ItemMetadataProjection> projections = projectionService.findAll(ids);
        Map<Long, ItemUserCounts> counts = personalService.countUsersAndKeepers(ids);
        Map<Long, String> games = gameService.getNames(
                internals.values().stream().map(ItemMetadataInternal::getGameId).distinct().toList());
        return items.stream()
                .filter(item -> internals.containsKey(item.internalId()))
                .map(item -> {
                    ItemMetadataInternal internal = internals.get(item.internalId());
                    ItemMetadataProjection projection = projections.get(item.internalId());
                    ItemUserCounts count = counts.getOrDefault(
                            item.internalId(), new ItemUserCounts(item.internalId(), 0, 0));
                    return new ItemStorageResponse(
                            internal.getId(), internal.getSourceModspace(), internal.getOriginalId(),
                            projection == null ? null : projection.getTitle(), internal.getGameId(),
                            games.get(internal.getGameId()), item.bytes(), item.revisions(), count.users(),
                            count.keepers()
                    );
                })
                .toList();
    }

    public List<GameStorageResponse> games() {
        List<ItemBytes> items = storageService.perItem();
        Map<Long, ItemMetadataInternal> internals = internalService.findAll(
                items.stream().map(ItemBytes::internalId).toList());
        Map<Long, Long> bytes = new HashMap<>();
        Map<Long, Integer> counts = new HashMap<>();
        for (ItemBytes item : items) {
            ItemMetadataInternal internal = internals.get(item.internalId());
            if (internal != null) {
                bytes.merge(internal.getGameId(), item.bytes(), Long::sum);
                counts.merge(internal.getGameId(), 1, Integer::sum);
            }
        }
        Map<Long, String> names = gameService.getNames(bytes.keySet());
        return bytes.entrySet().stream()
                .map(game -> new GameStorageResponse(game.getKey(), names.get(game.getKey()), game.getValue(),
                                                     counts.get(game.getKey())))
                .sorted(Comparator.comparingLong(GameStorageResponse::bytes).reversed())
                .toList();
    }

    public StorageCleanupResponse previewCleanup(StorageCleanupRequest request) {
        return toResponse(storageService.preview(toFilter(request)));
    }

    public StorageCleanupResponse runCleanup(StorageCleanupRequest request, long adminUserId) {
        return toResponse(storageService.queueDeletion(toFilter(request), adminUserId));
    }

    public int disableAutoBackup(long internalId) {
        internalService.require(internalId);
        return personalService.disableAutoBackup(internalId);
    }

    private ContentStorageService.CleanupFilter toFilter(StorageCleanupRequest request) {
        OffsetDateTime createdBefore = request.olderThanDays() == null ? null
                : OffsetDateTime.now(clock).minusDays(request.olderThanDays());
        Set<Long> excluded = request.unkeptOnly()
                ? personalService.findKept(revisionService.internalIdsWithSharedRevisions()) : Set.of();
        return new ContentStorageService.CleanupFilter(
                request.kind() == StorageCleanupRequest.Kind.UPLOADS, itemsOf(request), excluded,
                request.userId(), createdBefore, request.largerThanBytes(), request.keepLatest()
        );
    }

    private Set<Long> itemsOf(StorageCleanupRequest request) {
        if (request.gameId() == null) {
            return request.internalId() == null ? null : Set.of(request.internalId());
        }
        Set<Long> items = new HashSet<>(internalService.findIdsOfGame(request.gameId()));
        if (request.internalId() != null) {
            items.retainAll(Set.of(request.internalId()));
        }
        return items;
    }

    private static StorageCleanupResponse toResponse(ContentStorageService.CleanupResult result) {
        return new StorageCleanupResponse(result.revisions(), result.items(), result.bytes());
    }
}
