package notkirill.workshopmanager.item.registration;

import notkirill.workshopmanager.content.job.ContentJobService;
import notkirill.workshopmanager.exception.ExternalServiceException;
import notkirill.workshopmanager.game.GameService;
import notkirill.workshopmanager.item.ItemProperties;
import notkirill.workshopmanager.item.enums.ItemKind;
import notkirill.workshopmanager.item.enums.ItemLifecycleState;
import notkirill.workshopmanager.item.lifecycle.ItemLifecycleService;
import notkirill.workshopmanager.item.organization.relation.RelationService;
import notkirill.workshopmanager.item.personal.ItemMetadataPersonal;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.item.shared.ItemMetadataInternal;
import notkirill.workshopmanager.item.shared.ItemProjectionService;
import notkirill.workshopmanager.item.sync.SourceFetchService;
import notkirill.workshopmanager.item.sync.SyncOutcome;
import notkirill.workshopmanager.item.sync.SyncStatus;
import notkirill.workshopmanager.item.web.dto.ExternalItemRegisteringRequest;
import notkirill.workshopmanager.modspace.ModspaceAdapter;
import notkirill.workshopmanager.modspace.ModspaceRegistry;
import notkirill.workshopmanager.modspace.ModspaceType;
import notkirill.workshopmanager.ratelimit.exception.RateLimitExceededException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ItemRegistrationServiceTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2024-10-10T12:00:00Z"), ZoneOffset.UTC);
    private static final OffsetDateTime DAY_AGO = OffsetDateTime.now(CLOCK).minusHours(24);

    private static final long USER_ID = 1;
    private final Map<String, ItemMetadataInternal> byOriginal = new HashMap<>();
    private final Map<Long, ItemMetadataInternal> byId = new HashMap<>();
    private final Set<Long> removed = new HashSet<>();
    private final Map<Long, ItemMetadataPersonal> owned = new HashMap<>();
    private ItemInternalService internalService;
    private PersonalItemService personalService;
    private RelationService relationService;
    private ModspaceAdapter steam;
    private SourceFetchService sourceFetchService;
    private ItemProjectionService projectionService;
    private ItemRegistrationService service;
    private boolean ownsEveryItem;

    private static ItemMetadataPersonal personal(long personalId, long internalId) {
        ItemMetadataPersonal personal = new ItemMetadataPersonal(USER_ID, internalId, null, null, null, false);
        personal.setId(personalId);
        return personal;
    }

    @BeforeEach
    void setUp() {
        internalService = mock(ItemInternalService.class);
        steam = mock(ModspaceAdapter.class);
        sourceFetchService = mock(SourceFetchService.class);
        when(steam.type()).thenReturn(ModspaceType.STEAM);
        when(steam.isValidOriginalId(any())).thenReturn(true);
        when(internalService.findAll(any(ModspaceType.class), anyCollection())).thenAnswer(invocation -> {
            Collection<String> originalIds = invocation.getArgument(1);
            Map<String, ItemMetadataInternal> found = new HashMap<>();
            originalIds.stream().filter(byOriginal::containsKey).forEach(id -> found.put(id, byOriginal.get(id)));
            return found;
        });
        when(internalService.findAll(anyCollection())).thenAnswer(invocation -> {
            Collection<Long> ids = invocation.getArgument(0);
            Map<Long, ItemMetadataInternal> found = new HashMap<>();
            ids.stream().filter(id -> byId.containsKey(id) && !removed.contains(id))
                    .forEach(id -> found.put(id, byId.get(id)));
            return found;
        });
        when(steam.getDependencies(anyCollection())).thenAnswer(invocation -> {
            Collection<String> originalIds = invocation.getArgument(0);
            Map<String, List<String>> dependencies = new HashMap<>();
            originalIds.forEach(id -> dependencies.put(id, steam.getDependencies(id)));
            return dependencies;
        });

        personalService = mock(PersonalItemService.class);
        relationService = mock(RelationService.class);
        when(personalService.findOfInternal(anyLong(), anyLong())).thenReturn(Optional.empty());
        when(personalService.findOwnedAll(eq(USER_ID), anyCollection())).thenAnswer(invocation -> {
            Collection<Long> ids = invocation.getArgument(1);
            return ids.stream()
                    .map(id -> owned.containsKey(id) ? owned.get(id) : ownsEveryItem ? personal(id, id) : null)
                    .filter(Objects::nonNull)
                    .toList();
        });
        when(personalService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        projectionService = mock(ItemProjectionService.class);

        service = newService(new ItemProperties(null, null, null));
    }

    @Test
    void knownActiveItemIsAttachedWithoutAskingTheModspace() {
        known("100", 7, ItemLifecycleState.ACTIVE);

        List<RegistrationResult> results = register("100");

        assertThat(results).extracting(RegistrationResult::status)
                .containsExactly(RegistrationResult.Status.REGISTERED);
        assertThat(results.getFirst().internalId()).isEqualTo(7);
        verify(sourceFetchService, never()).sync(any(), any());
    }

    @Test
    void unknownAndOrphanedItemsAreFetched() {
        known("100", 7, ItemLifecycleState.ACTIVE);
        known("200", 8, ItemLifecycleState.ORPHANED);
        when(sourceFetchService.sync(eq(ModspaceType.STEAM), any())).thenReturn(List.of(
                new SyncOutcome("200", SyncStatus.SYNCED, 8L, false, false),
                synced("300", 9L, SyncStatus.SYNCED),
                synced("400", 10L, SyncStatus.UNAVAILABLE)
        ));

        List<RegistrationResult> results = register("100", "200", "300", "400");

        verify(sourceFetchService).sync(ModspaceType.STEAM, Set.of("200", "300", "400"));
        assertThat(results)
                .extracting(RegistrationResult::originalId, RegistrationResult::status)
                .containsExactly(
                        tuple("100", RegistrationResult.Status.REGISTERED),
                        tuple("200", RegistrationResult.Status.REGISTERED),
                        tuple("300", RegistrationResult.Status.REGISTERED),
                        tuple("400", RegistrationResult.Status.REGISTERED)
                );
    }

    @Test
    void failedFetchFailsOnlyTheFetchedItems() {
        known("100", 7, ItemLifecycleState.ACTIVE);
        when(sourceFetchService.sync(eq(ModspaceType.STEAM), any())).thenThrow(
                new ExternalServiceException("STEAM_API_ERROR", "Steam GetDetails request failed: HTTP 503", true));

        List<RegistrationResult> results = register("100", "300");

        assertThat(results)
                .extracting(RegistrationResult::originalId, RegistrationResult::status)
                .containsExactly(
                        tuple("100", RegistrationResult.Status.REGISTERED),
                        tuple("300", RegistrationResult.Status.FAILED)
                );
    }

    @Test
    void itemRemovedBeforeAttachingFailsOnlyItself() {
        known("100", 7, ItemLifecycleState.ACTIVE);
        when(sourceFetchService.sync(eq(ModspaceType.STEAM), any())).thenReturn(List.of(
                synced("300", 9L, SyncStatus.SYNCED)
        ));
        removed.add(9L);

        List<RegistrationResult> results = register("100", "300");

        assertThat(results)
                .extracting(RegistrationResult::originalId, RegistrationResult::status)
                .containsExactly(
                        tuple("100", RegistrationResult.Status.REGISTERED),
                        tuple("300", RegistrationResult.Status.FAILED)
                );
    }

    @Test
    void itemAlreadyInTheLibraryIsReportedWithoutSavingAnything() {
        known("100", 7, ItemLifecycleState.ACTIVE);
        when(personalService.findOfInternals(eq(USER_ID), anyCollection())).thenReturn(List.of(personal(70, 7)));

        List<RegistrationResult> results = register("100");

        assertThat(results).extracting(RegistrationResult::status, RegistrationResult::personalId)
                .containsExactly(tuple(RegistrationResult.Status.ALREADY_REGISTERED, 70L));
        verify(personalService, never()).save(any());
    }

    @Test
    void idTheSourceDidNotAnswerForFailsOnItsOwn() {
        when(sourceFetchService.sync(eq(ModspaceType.STEAM), any())).thenReturn(List.of(
                synced("300", 9L, SyncStatus.SYNCED)
        ));

        List<RegistrationResult> results = register("300", "400");

        assertThat(results)
                .extracting(RegistrationResult::originalId, RegistrationResult::status, RegistrationResult::reason)
                .containsExactly(
                        tuple("300", RegistrationResult.Status.REGISTERED, null),
                        tuple("400", RegistrationResult.Status.FAILED, "NOT_RETURNED_BY_SOURCE")
                );
    }

    @Test
    void dependenciesOfAllRootsAreFetchedOncePerLayer() {
        fetchableTree();
        when(steam.getDependencies("100")).thenReturn(List.of("110"));
        when(steam.getDependencies("200")).thenReturn(List.of("210"));
        when(steam.getDependencies("110")).thenReturn(List.of("111"));

        List<RegistrationResult> results = registerWithDependencies("100", "200");

        verify(sourceFetchService).sync(ModspaceType.STEAM, Set.of("100", "200"));
        verify(sourceFetchService).sync(ModspaceType.STEAM, Set.of("110", "210"));
        verify(sourceFetchService).sync(ModspaceType.STEAM, Set.of("111"));
        verifyNoMoreInteractions(sourceFetchService);
        assertThat(results)
                .extracting(RegistrationResult::originalId, RegistrationResult::dependencyOf)
                .containsExactly(
                        tuple("100", null), tuple("200", null),
                        tuple("110", 100L), tuple("210", 200L), tuple("111", 110L)
                );
    }

    @Test
    void dependencyLimitCountsAllRootsTogether() {
        service = newService(new ItemProperties(null, 2, null));
        fetchableTree();
        when(steam.getDependencies("100")).thenReturn(List.of("110"));
        when(steam.getDependencies("200")).thenReturn(List.of("210"));
        when(steam.getDependencies("300")).thenReturn(List.of("310"));

        List<RegistrationResult> results = registerWithDependencies("100", "200", "300");

        verify(sourceFetchService).sync(ModspaceType.STEAM, Set.of("110", "210"));
        verify(sourceFetchService, never()).sync(eq(ModspaceType.STEAM), argThat(ids -> ids.contains("310")));
        assertThat(results).extracting(RegistrationResult::originalId)
                .containsExactly("100", "200", "300", "110", "210");
    }

    private void fetchableTree() {
        when(sourceFetchService.sync(eq(ModspaceType.STEAM), any())).thenAnswer(invocation -> {
            Collection<String> ids = invocation.getArgument(1);
            return ids.stream()
                    .map(id -> synced(id, Long.parseLong(id), SyncStatus.SYNCED))
                    .toList();
        });
        when(personalService.save(any())).thenAnswer(invocation -> {
            ItemMetadataPersonal personal = invocation.getArgument(0);
            personal.setId(personal.getInternalMetadataId());
            return personal;
        });
        ownsEveryItem = true;
    }

    private ItemRegistrationService newService(ItemProperties properties) {
        return new ItemRegistrationService(
                new ModspaceRegistry(List.of(steam)), sourceFetchService,
                internalService, projectionService, mock(ItemLifecycleService.class), personalService,
                relationService, mock(ContentJobService.class), mock(GameService.class),
                properties, mock(PlatformTransactionManager.class), CLOCK
        );
    }

    @Test
    void membersOfACollectionAreRegisteredButNotLinkedAsDependencies() {
        source("500", 5, 50, ItemKind.COLLECTION);
        known("600", 6, ItemLifecycleState.ACTIVE);
        when(steam.getDependencies("500")).thenReturn(List.of("600"));

        List<RegistrationResult> results = service.registerDependencies(USER_ID, List.of(50L), false);

        assertThat(results)
                .extracting(
                        RegistrationResult::originalId, RegistrationResult::status, RegistrationResult::dependencyOf)
                .containsExactly(tuple("600", RegistrationResult.Status.REGISTERED, 50L));
        verify(relationService, never()).linkDependency(anyLong(), anyLong(), anyLong());
    }

    @Test
    void requiredItemsOfANormalItemAreLinkedAsDependencies() {
        source("500", 5, 50, ItemKind.ITEM);
        known("600", 6, ItemLifecycleState.ACTIVE);
        when(steam.getDependencies("500")).thenReturn(List.of("600"));

        service.registerDependencies(USER_ID, List.of(50L), false);

        verify(relationService).linkDependency(eq(USER_ID), eq(50L), anyLong());
    }

    private ItemMetadataInternal known(String originalId, long internalId, ItemLifecycleState state) {
        ItemMetadataInternal internal = new ItemMetadataInternal(ModspaceType.STEAM, 1, originalId);
        internal.setId(internalId);
        internal.setLifecycleState(state);
        byOriginal.put(originalId, internal);
        byId.put(internalId, internal);
        return internal;
    }

    private SyncOutcome synced(String originalId, long internalId, SyncStatus status) {
        ItemMetadataInternal internal = new ItemMetadataInternal(ModspaceType.STEAM, 1, originalId);
        internal.setId(internalId);
        byId.put(internalId, internal);
        return new SyncOutcome(originalId, status, internalId, false, false);
    }

    private void source(String originalId, long internalId, long personalId, ItemKind kind) {
        ItemMetadataInternal internal = known(originalId, internalId, ItemLifecycleState.ACTIVE);
        internal.setKind(kind);
        owned.put(personalId, personal(personalId, internalId));
    }

    private List<RegistrationResult> register(String... originalIds) {
        return service.registerExternal(
                USER_ID, new ExternalItemRegisteringRequest(
                        List.of(new ExternalItemRegisteringRequest.ModspaceItems(
                                ModspaceType.STEAM, List.of(originalIds))),
                        false, false
                )
        );
    }

    private List<RegistrationResult> registerWithDependencies(String... originalIds) {
        return service.registerExternal(
                USER_ID, new ExternalItemRegisteringRequest(
                        List.of(new ExternalItemRegisteringRequest.ModspaceItems(
                                ModspaceType.STEAM, List.of(originalIds))),
                        false, true
                )
        );
    }

    @Test
    void requestPastTheDailyLimitIsRefusedBeforeAnythingIsFetched() {
        service = newService(new ItemProperties(null, null, 10));
        when(personalService.countExternalRegisteredSince(USER_ID, DAY_AGO)).thenReturn(9L);

        assertThatThrownBy(() -> register("100", "200"))
                .isInstanceOfSatisfying(
                        RateLimitExceededException.class,
                        e -> assertThat(e.getCode()).isEqualTo("ITEM_REGISTRATION_LIMIT")
                );
        verifyNoInteractions(sourceFetchService);
    }

    @Test
    void requestUpToTheDailyLimitPasses() {
        service = newService(new ItemProperties(null, null, 10));
        when(personalService.countExternalRegisteredSince(USER_ID, DAY_AGO)).thenReturn(9L);
        known("100", 7, ItemLifecycleState.ACTIVE);

        assertThat(register("100")).extracting(RegistrationResult::status)
                .containsExactly(RegistrationResult.Status.REGISTERED);
    }

    @Test
    void addingDependenciesStopsOnceTheLimitIsReached() {
        service = newService(new ItemProperties(null, null, 10));
        when(personalService.countExternalRegisteredSince(USER_ID, DAY_AGO)).thenReturn(10L);

        assertThatThrownBy(() -> service.registerDependencies(USER_ID, List.of(1L), false))
                .isInstanceOf(RateLimitExceededException.class);
    }
}
