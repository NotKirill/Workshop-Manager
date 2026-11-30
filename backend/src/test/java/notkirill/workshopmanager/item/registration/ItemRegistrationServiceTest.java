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
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ItemRegistrationServiceTest {
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2024-10-10T12:00:00Z"), ZoneOffset.UTC);
    private static final OffsetDateTime DAY_AGO = OffsetDateTime.now(CLOCK).minusHours(24);

    private static final long USER_ID = 1;

    private ItemInternalService internalService;
    private PersonalItemService personalService;
    private RelationService relationService;
    private ModspaceAdapter steam;
    private SourceFetchService sourceFetchService;
    private ItemProjectionService projectionService;
    private ItemRegistrationService service;

    @BeforeEach
    void setUp() {
        internalService = mock(ItemInternalService.class);
        steam = mock(ModspaceAdapter.class);
        sourceFetchService = mock(SourceFetchService.class);
        when(steam.type()).thenReturn(ModspaceType.STEAM);
        when(steam.isValidOriginalId(any())).thenReturn(true);
        when(internalService.find(any(), any())).thenReturn(Optional.empty());
        when(internalService.find(anyLong())).thenAnswer(invocation ->
                                                                 Optional.of(
                                                                         new ItemMetadataInternal(
                                                                                 ModspaceType.STEAM, 1,
                                                                                 "fetched"
                                                                         )));

        personalService = mock(PersonalItemService.class);
        relationService = mock(RelationService.class);
        when(personalService.findOfInternal(anyLong(), anyLong())).thenReturn(Optional.empty());
        when(personalService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        projectionService = mock(ItemProjectionService.class);
        when(projectionService.find(anyLong())).thenReturn(Optional.empty());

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
                new SyncOutcome("300", SyncStatus.SYNCED, 9L, false, false),
                new SyncOutcome("400", SyncStatus.UNAVAILABLE, 10L, false, false)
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
                new SyncOutcome("300", SyncStatus.SYNCED, 9L, false, false)
        ));
        when(internalService.find(9L)).thenReturn(Optional.empty());

        List<RegistrationResult> results = register("100", "300");

        assertThat(results)
                .extracting(RegistrationResult::originalId, RegistrationResult::status)
                .containsExactly(
                        tuple("100", RegistrationResult.Status.REGISTERED),
                        tuple("300", RegistrationResult.Status.FAILED)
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
                    .map(id -> new SyncOutcome(id, SyncStatus.SYNCED, Long.parseLong(id), false, false))
                    .toList();
        });
        when(personalService.save(any())).thenAnswer(invocation -> {
            ItemMetadataPersonal personal = invocation.getArgument(0);
            personal.setId(personal.getInternalMetadataId());
            return personal;
        });
        when(personalService.findOwned(eq(USER_ID), anyLong())).thenAnswer(invocation -> {
            long id = invocation.getArgument(1);
            return Optional.of(new ItemMetadataPersonal(USER_ID, id, null, null, null, false));
        });
        when(internalService.require(anyLong())).thenAnswer(invocation -> {
            long id = invocation.getArgument(0);
            return new ItemMetadataInternal(ModspaceType.STEAM, 1, String.valueOf(id));
        });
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
        when(internalService.find(ModspaceType.STEAM, originalId)).thenReturn(Optional.of(internal));
        when(internalService.find(internalId)).thenReturn(Optional.of(internal));
        return internal;
    }

    private void source(String originalId, long internalId, long personalId, ItemKind kind) {
        ItemMetadataInternal internal = known(originalId, internalId, ItemLifecycleState.ACTIVE);
        internal.setKind(kind);
        when(internalService.require(internalId)).thenReturn(internal);
        when(personalService.findOwned(USER_ID, personalId)).thenReturn(Optional.of(
                new ItemMetadataPersonal(USER_ID, internalId, null, null, null, false)));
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
