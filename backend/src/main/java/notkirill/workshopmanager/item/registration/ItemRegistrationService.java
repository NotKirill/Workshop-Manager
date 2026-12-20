package notkirill.workshopmanager.item.registration;

import jakarta.annotation.Nullable;
import notkirill.workshopmanager.content.job.ContentJobService;
import notkirill.workshopmanager.exception.ApiException;
import notkirill.workshopmanager.exception.BadRequestException;
import notkirill.workshopmanager.game.GameService;
import notkirill.workshopmanager.item.ItemProperties;
import notkirill.workshopmanager.item.enums.ItemKind;
import notkirill.workshopmanager.item.enums.ItemLifecycleState;
import notkirill.workshopmanager.item.enums.ItemSourceStatus;
import notkirill.workshopmanager.item.lifecycle.ItemLifecycleService;
import notkirill.workshopmanager.item.organization.relation.RelationService;
import notkirill.workshopmanager.item.personal.ItemMetadataPersonal;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.item.registration.RegistrationResult.Status;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.item.shared.ItemMetadataInternal;
import notkirill.workshopmanager.item.shared.ItemMetadataProjection;
import notkirill.workshopmanager.item.shared.ItemProjectionService;
import notkirill.workshopmanager.item.sync.SourceFetchService;
import notkirill.workshopmanager.item.sync.SyncOutcome;
import notkirill.workshopmanager.item.web.dto.ExternalItemRegisteringRequest;
import notkirill.workshopmanager.item.web.dto.LocalItemRegisteringRequest;
import notkirill.workshopmanager.modspace.ModspaceAdapter;
import notkirill.workshopmanager.modspace.ModspaceRegistry;
import notkirill.workshopmanager.modspace.ModspaceType;
import notkirill.workshopmanager.ratelimit.exception.RateLimitExceededException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class ItemRegistrationService {
    public static final int MAX_ITEMS_PER_REQUEST = 500;
    private static final Logger log = LoggerFactory.getLogger(ItemRegistrationService.class);

    private final ModspaceRegistry modspaceRegistry;
    private final SourceFetchService sourceFetchService;
    private final ItemInternalService internalService;
    private final ItemProjectionService projectionService;
    private final ItemLifecycleService lifecycleService;
    private final PersonalItemService personalService;
    private final RelationService relationService;
    private final ContentJobService contentJobService;
    private final GameService gameService;
    private final ItemProperties properties;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    @Autowired
    public ItemRegistrationService(ModspaceRegistry modspaceRegistry, SourceFetchService sourceFetchService,
                                   ItemInternalService internalService, ItemProjectionService projectionService,
                                   ItemLifecycleService lifecycleService, PersonalItemService personalService,
                                   RelationService relationService, ContentJobService contentJobService,
                                   GameService gameService, ItemProperties properties,
                                   PlatformTransactionManager transactionManager, Clock clock) {
        this.modspaceRegistry = modspaceRegistry;
        this.sourceFetchService = sourceFetchService;
        this.internalService = internalService;
        this.projectionService = projectionService;
        this.lifecycleService = lifecycleService;
        this.personalService = personalService;
        this.relationService = relationService;
        this.contentJobService = contentJobService;
        this.gameService = gameService;
        this.properties = properties;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    private static RegistrationResult result(ModspaceType modspace, String originalId, Status status,
                                             Long personalId, Long internalId, String title, String reason,
                                             Long dependencyOf) {
        return new RegistrationResult(
                modspace, originalId, status, personalId, internalId, title, reason,
                dependencyOf
        );
    }

    @Nullable
    private static String unavailableReason(boolean unavailable, @Nullable String title) {
        if (!unavailable) {
            return null;
        }
        return title != null ? "SOURCE_UNAVAILABLE" : "SOURCE_UNKNOWN";
    }

    public List<RegistrationResult> registerExternal(long userId, ExternalItemRegisteringRequest request) {
        List<RegistrationResult> results = new ArrayList<>();
        Map<ModspaceType, Set<String>> byModspace = new LinkedHashMap<>();
        for (ExternalItemRegisteringRequest.ModspaceItems group : request.items()) {
            ModspaceAdapter adapter = modspaceRegistry.get(group.modspace());
            for (String rawId : group.originalIds()) {
                String originalId = rawId.strip();
                if (!adapter.isValidOriginalId(originalId)) {
                    results.add(result(
                            group.modspace(), originalId, Status.INVALID, null, null, null,
                            "INVALID_ID", null
                    ));
                    continue;
                }
                byModspace.computeIfAbsent(group.modspace(), m -> new LinkedHashSet<>()).add(originalId);
            }
        }

        requireDailyRoom(userId, byModspace.values().stream().mapToInt(Set::size).sum());
        for (Map.Entry<ModspaceType, Set<String>> entry : byModspace.entrySet()) {
            results.addAll(registerResolved(userId, entry.getKey(), entry.getValue(), request.autoBackup(), null));
        }

        if (Boolean.TRUE.equals(request.includeDependencies())) {
            List<Long> roots = results.stream()
                    .map(RegistrationResult::personalId)
                    .filter(Objects::nonNull)
                    .toList();
            results.addAll(registerDependencyTree(userId, roots, request.autoBackup(), new HashSet<>()));
        }
        return results;
    }

    public List<RegistrationResult> registerDependencies(long userId, Collection<Long> rootPersonalIds,
                                                         boolean autoBackup) {
        requireDailyRoom(userId, 0);
        return registerDependencyTree(userId, rootPersonalIds, autoBackup, new HashSet<>());
    }

    private void requireDailyRoom(long userId, int requested) {
        long added = personalService.countExternalRegisteredSince(
                userId,
                OffsetDateTime.now(clock).minusHours(24)
        );
        int limit = properties.dailyRegistrationLimit();
        if (added >= limit || added + requested > limit) {
            throw new RateLimitExceededException(
                    "ITEM_REGISTRATION_LIMIT",
                    "Adding " + requested + " items would go past the limit of " + limit + " in 24 hours ("
                            + added + " added)"
            );
        }
    }

    public List<RegistrationResult> reviewDependencies(long userId, long personalId, Collection<String> add,
                                                       Collection<Long> remove) {
        ItemMetadataPersonal personal = personalService.requireOwned(userId, personalId);
        List<RegistrationResult> results = new ArrayList<>();
        if (!add.isEmpty()) {
            requireDailyRoom(userId, add.size());
            ItemMetadataInternal internal = internalService.require(personal.getInternalMetadataId());
            ModspaceAdapter adapter = modspaceRegistry.get(internal.getSourceModspace());
            if (!adapter.getDependencies(internal.getOriginalId()).containsAll(add)) {
                throw new BadRequestException(
                        "NOT_A_DEPENDENCY",
                        "Only items the source declares as dependencies can be added"
                );
            }
            List<Long> added = new ArrayList<>();
            for (RegistrationResult dependency : registerResolved(
                    userId, internal.getSourceModspace(), add,
                    personal.isAutoBackup(), personalId
            )) {
                results.add(dependency);
                if (dependency.personalId() != null) {
                    if (internal.getKind() != ItemKind.COLLECTION) {
                        relationService.linkDependency(userId, personalId, dependency.personalId());
                    }
                    added.add(dependency.personalId());
                }
            }
            results.addAll(registerDependencyTree(
                    userId, added, personal.isAutoBackup(), new HashSet<>(Set.of(personalId))));
        }
        for (long targetId : remove) {
            relationService.unlinkDependency(userId, personalId, targetId);
        }
        personal.setDependenciesNeedReview(false);
        personalService.save(personal);
        return results;
    }

    public RegistrationResult registerLocal(long userId, LocalItemRegisteringRequest request) {
        long gameId;
        if (request.gameId() != null) {
            gameService.requirePickable(userId, request.gameId());
            gameId = request.gameId();
        } else {
            gameId = gameService.create(request.gameName()).getId();
        }

        String originalId = UUID.randomUUID().toString();
        ItemMetadataPersonal personal = transactionTemplate.execute(status -> {
            ItemMetadataInternal internal = internalService.createLocal(gameId, originalId);
            return personalService.save(new ItemMetadataPersonal(
                    userId, internal.getId(),
                    request.title(), request.description(), request.userCommentary(), false
            ));
        });
        return result(
                ModspaceType.LOCAL, originalId, Status.REGISTERED, personal.getId(),
                personal.getInternalMetadataId(), personal.getTitle(), null, null
        );
    }

    private List<RegistrationResult> registerDependencyTree(long userId, Collection<Long> rootPersonalIds,
                                                            boolean autoBackup, Set<Long> visited) {
        List<RegistrationResult> results = new ArrayList<>();
        List<Long> layer = new ArrayList<>(rootPersonalIds);
        int registered = 0;
        for (int depth = 0; depth < properties.maxDependencyDepth() && !layer.isEmpty()
                && registered < properties.maxDependencyItems(); depth++) {
            Deque<Parent> parents = new ArrayDeque<>(parentsWithDependencies(userId, layer, visited));
            List<Long> next = new ArrayList<>();
            while (!parents.isEmpty() && registered < properties.maxDependencyItems()) {
                List<Parent> chunk = takeWithinLimit(parents, properties.maxDependencyItems() - registered);
                Set<Long> collections = new HashSet<>();
                chunk.stream().filter(Parent::collection).forEach(parent -> collections.add(parent.personalId()));
                for (RegistrationResult dependency : registerDependenciesOf(userId, chunk, autoBackup)) {
                    results.add(dependency);
                    if (dependency.personalId() != null) {
                        if (!collections.contains(dependency.dependencyOf())) {
                            relationService.linkDependency(userId, dependency.dependencyOf(), dependency.personalId());
                        }
                        if (dependency.status() == Status.REGISTERED) {
                            registered++;
                        }
                        next.add(dependency.personalId());
                    }
                }
            }
            layer = next;
        }
        List<Long> tracked = new ArrayList<>(rootPersonalIds);
        results.stream().map(RegistrationResult::personalId).filter(Objects::nonNull).forEach(tracked::add);
        personalService.trackDependencies(tracked);
        return results;
    }

    private List<Parent> parentsWithDependencies(long userId, List<Long> layer, Set<Long> visited) {
        List<Long> fresh = layer.stream().filter(visited::add).toList();
        Map<Long, ItemMetadataPersonal> personals = new HashMap<>();
        personalService.findOwnedAll(userId, fresh).forEach(personal -> personals.put(personal.getId(), personal));
        Map<Long, ItemMetadataInternal> internals = internalService.findAll(
                personals.values().stream().map(ItemMetadataPersonal::getInternalMetadataId).toList());
        Map<ModspaceType, Map<String, List<String>>> dependencies = dependenciesOf(internals.values());
        List<Parent> parents = new ArrayList<>();
        for (long personalId : fresh) {
            ItemMetadataPersonal personal = personals.get(personalId);
            if (personal == null) {
                continue;
            }
            ItemMetadataInternal internal = internals.get(personal.getInternalMetadataId());
            List<String> dependencyIds = dependencies.getOrDefault(internal.getSourceModspace(), Map.of())
                    .getOrDefault(internal.getOriginalId(), List.of());
            if (!dependencyIds.isEmpty()) {
                parents.add(new Parent(
                        personalId, internal.getSourceModspace(), dependencyIds,
                        internal.getKind() == ItemKind.COLLECTION
                ));
            }
        }
        return parents;
    }

    private Map<ModspaceType, Map<String, List<String>>> dependenciesOf(Collection<ItemMetadataInternal> internals) {
        Map<ModspaceType, List<String>> byModspace = new EnumMap<>(ModspaceType.class);
        internals.forEach(internal -> byModspace.computeIfAbsent(internal.getSourceModspace(), m -> new ArrayList<>())
                .add(internal.getOriginalId()));
        Map<ModspaceType, Map<String, List<String>>> result = new EnumMap<>(ModspaceType.class);
        byModspace.forEach((modspace, originalIds) -> modspaceRegistry.find(modspace)
                .ifPresent(adapter -> result.put(modspace, adapter.getDependencies(originalIds))));
        return result;
    }

    private List<Parent> takeWithinLimit(Deque<Parent> parents, int budget) {
        List<Parent> chunk = new ArrayList<>();
        int planned = 0;
        while (!parents.isEmpty() && planned < budget) {
            Parent parent = parents.poll();
            chunk.add(parent);
            planned += parent.dependencyIds().size();
        }
        return chunk;
    }

    private List<RegistrationResult> registerDependenciesOf(long userId, List<Parent> parents, boolean autoBackup) {
        Map<ModspaceType, List<Parent>> byModspace = new EnumMap<>(ModspaceType.class);
        for (Parent parent : parents) {
            byModspace.computeIfAbsent(parent.modspace(), m -> new ArrayList<>()).add(parent);
        }
        List<RegistrationResult> results = new ArrayList<>();
        for (Map.Entry<ModspaceType, List<Parent>> entry : byModspace.entrySet()) {
            Set<String> dependencyIds = new LinkedHashSet<>();
            entry.getValue().forEach(parent -> dependencyIds.addAll(parent.dependencyIds()));
            Resolved resolved = resolve(entry.getKey(), dependencyIds);
            for (Parent parent : entry.getValue()) {
                results.addAll(attachResolved(
                        userId, entry.getKey(), resolved, parent.dependencyIds(), autoBackup,
                        parent.personalId()
                ));
            }
        }
        return results;
    }

    private List<RegistrationResult> registerResolved(long userId, ModspaceType modspace,
                                                      Collection<String> originalIds, boolean autoBackup,
                                                      Long dependencyOf) {
        return attachResolved(
                userId, modspace, resolve(modspace, originalIds), originalIds, autoBackup,
                dependencyOf
        );
    }

    private Resolved resolve(ModspaceType modspace, Collection<String> originalIds) {
        Set<String> unique = new LinkedHashSet<>(originalIds);
        Map<String, ItemMetadataInternal> known = internalService.findAll(modspace, unique);
        Map<String, Long> internalIds = new HashMap<>();
        Set<String> toFetch = new LinkedHashSet<>();
        for (String originalId : unique) {
            ItemMetadataInternal internal = known.get(originalId);
            if (internal != null && internal.getLifecycleState() == ItemLifecycleState.ACTIVE) {
                internalIds.put(originalId, internal.getId());
            } else {
                toFetch.add(originalId);
            }
        }

        String fetchError = null;
        if (!toFetch.isEmpty()) {
            try {
                for (SyncOutcome outcome : sourceFetchService.sync(modspace, toFetch)) {
                    internalIds.put(outcome.originalId(), outcome.internalId());
                }
            } catch (ApiException e) {
                log.warn("Sync with {} failed during registration: {}", modspace, e.getMessage());
                fetchError = e.getCode();
            }
        }
        return new Resolved(internalIds, toFetch, fetchError);
    }

    private List<RegistrationResult> attachResolved(long userId, ModspaceType modspace, Resolved resolved,
                                                    Collection<String> originalIds, boolean autoBackup,
                                                    Long dependencyOf) {
        Set<String> unique = new LinkedHashSet<>(originalIds);
        List<Long> ids = unique.stream().map(resolved.internalIds()::get).filter(Objects::nonNull).distinct().toList();
        Map<Long, ItemMetadataInternal> internals = internalService.findAll(ids);
        Map<Long, ItemMetadataProjection> projections = projectionService.findAll(ids);
        Map<Long, ItemMetadataPersonal> owned = new HashMap<>();
        personalService.findOfInternals(userId, ids).forEach(p -> owned.put(p.getInternalMetadataId(), p));
        List<RegistrationResult> results = new ArrayList<>();
        for (String originalId : unique) {
            Long internalId = resolved.internalIds().get(originalId);
            if (resolved.fetchError() != null && resolved.fetched().contains(originalId)) {
                results.add(result(
                        modspace, originalId, Status.FAILED, null, null, null, resolved.fetchError(),
                        dependencyOf
                ));
            } else if (internalId == null) {
                results.add(result(
                        modspace, originalId, Status.FAILED, null, null, null, "NOT_RETURNED_BY_SOURCE",
                        dependencyOf
                ));
            } else {
                ItemMetadataProjection projection = projections.get(internalId);
                results.add(attach(
                        userId, modspace, originalId, internalId, internals.get(internalId),
                        projection == null ? null : projection.getTitle(), owned.get(internalId), autoBackup,
                        dependencyOf
                ));
            }
        }
        return results;
    }

    private RegistrationResult attach(long userId, ModspaceType modspace, String originalId, long internalId,
                                      @Nullable ItemMetadataInternal current, @Nullable String title,
                                      @Nullable ItemMetadataPersonal owned, boolean autoBackup, Long dependencyOf) {
        if (current == null) {
            return result(
                    modspace, originalId, Status.FAILED, null, internalId, null,
                    "ITEM_BEING_DELETED", dependencyOf
            );
        }
        String reason = unavailableReason(current.getSourceStatus() == ItemSourceStatus.UNAVAILABLE, title);
        if (owned != null) {
            return result(
                    modspace, originalId, Status.ALREADY_REGISTERED, owned.getId(), internalId, title, reason,
                    dependencyOf
            );
        }
        boolean backup = autoBackup && internalService.supportsBackup(current);
        try {
            Attachment attachment = transactionTemplate.execute(status -> {
                lifecycleService.prepareForRegistration(internalId);
                Optional<ItemMetadataPersonal> existing = personalService.findOfInternal(userId, internalId);
                if (existing.isPresent()) {
                    return new Attachment(existing.get(), false);
                }
                return new Attachment(
                        personalService.save(
                                new ItemMetadataPersonal(userId, internalId, null, null, null, backup)), true
                );
            });
            if (attachment.created() && backup) {
                contentJobService.requestAutomaticBackup(internalId, userId);
            }
            return result(
                    modspace, originalId,
                    attachment.created() ? Status.REGISTERED : Status.ALREADY_REGISTERED,
                    attachment.personal().getId(), internalId, title, reason, dependencyOf
            );
        } catch (ApiException e) {
            return result(
                    modspace, originalId, Status.FAILED, null, internalId, title, e.getCode(),
                    dependencyOf
            );
        } catch (DataIntegrityViolationException _) {
            // The same user registered the same item concurrently
            return personalService.findOfInternal(userId, internalId)
                    .map(p -> result(
                            modspace, originalId, Status.ALREADY_REGISTERED, p.getId(), internalId,
                            title, reason, dependencyOf
                    ))
                    .orElseGet(() -> result(
                            modspace, originalId, Status.FAILED, null, internalId, title,
                            "CONCURRENT_CHANGE", dependencyOf
                    ));
        }
    }

    private record Attachment(ItemMetadataPersonal personal, boolean created) {
    }

    private record Parent(long personalId, ModspaceType modspace, List<String> dependencyIds, boolean collection) {
    }

    private record Resolved(Map<String, Long> internalIds, Set<String> fetched, @Nullable String fetchError) {
    }
}
