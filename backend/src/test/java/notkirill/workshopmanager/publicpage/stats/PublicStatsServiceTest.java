package notkirill.workshopmanager.publicpage.stats;

import notkirill.workshopmanager.content.usage.ContentUsageService;
import notkirill.workshopmanager.item.enums.ItemLifecycleState;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.modspace.ModspaceType;
import notkirill.workshopmanager.publicpage.PublicPageProperties;
import notkirill.workshopmanager.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class PublicStatsServiceTest {
    private UserService userService;
    private ItemInternalService internalService;
    private PersonalItemService personalItemService;
    private ContentUsageService usageService;
    private ValueOperations<String, String> values;
    private StringRedisTemplate redis;
    private PublicStatsService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        userService = mock(UserService.class);
        internalService = mock(ItemInternalService.class);
        personalItemService = mock(PersonalItemService.class);
        usageService = mock(ContentUsageService.class);
        redis = mock(StringRedisTemplate.class);
        values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        PublicPageProperties properties = new PublicPageProperties(
                true, null, new PublicPageProperties.Stats(true, Duration.ofHours(1)));
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        service = new PublicStatsService(userService, internalService, personalItemService, usageService, redis,
                                         properties, clock);
    }

    @Test
    void storesRoundedNumbersForTwoIntervals() {
        when(userService.countActive()).thenReturn(3L);
        when(internalService.countByLifecycleState(ItemLifecycleState.ACTIVE)).thenReturn(1234L);
        when(internalService.countActive(ModspaceType.STEAM)).thenReturn(1200L);
        when(internalService.countActive(ModspaceType.LOCAL)).thenReturn(34L);
        when(personalItemService.countAll()).thenReturn(2500L);
        when(internalService.countGamesWithActiveItems()).thenReturn(12L);
        when(usageService.totals()).thenReturn(new ContentUsageService.Totals(1_000_000_000L, 234_567_890L));
        when(usageService.countRevisions()).thenReturn(456L);

        PublicStats stats = service.refresh();

        assertThat(stats.users()).isNull();
        assertThat(stats.items()).isEqualTo(1200);
        assertThat(stats.steamItems()).isEqualTo(1200);
        assertThat(stats.localItems()).isEqualTo(34);
        assertThat(stats.libraryEntries()).isEqualTo(2500);
        assertThat(stats.games()).isEqualTo(12);
        assertThat(stats.backupBytes()).isEqualTo(1_200_000_000L);
        assertThat(stats.backupRevisions()).isEqualTo(450);
        ArgumentCaptor<String> json = ArgumentCaptor.forClass(String.class);
        verify(values).set(eq(PublicStatsService.KEY), json.capture(), eq(Duration.ofHours(2)));

        when(values.get(PublicStatsService.KEY)).thenReturn(json.getValue());
        assertThat(service.find()).contains(stats);
    }

    @Test
    void nothingStoredYet() {
        when(values.get(PublicStatsService.KEY)).thenReturn(null);

        assertThat(service.find()).isEmpty();
    }

    @Test
    void unreadableOrUnreachableRedisHidesTheNumbers() {
        when(values.get(PublicStatsService.KEY)).thenReturn("{not json");
        assertThat(service.find()).isEmpty();

        when(values.get(PublicStatsService.KEY)).thenThrow(new RedisConnectionFailureException("down"));
        assertThat(service.find()).isEmpty();
    }

    @Test
    void startCountsWhenNothingIsStored() {
        when(redis.hasKey(PublicStatsService.KEY)).thenReturn(false);
        when(usageService.totals()).thenReturn(new ContentUsageService.Totals(0, 0));

        service.refreshIfMissing();

        verify(values).set(eq(PublicStatsService.KEY), anyString(), eq(Duration.ofHours(2)));
    }

    @Test
    void startKeepsStoredNumbers() {
        when(redis.hasKey(PublicStatsService.KEY)).thenReturn(true);

        service.refreshIfMissing();

        verifyNoInteractions(usageService, userService);
    }

    @Test
    void unreachableRedisDoesNotStopTheStart() {
        when(redis.hasKey(PublicStatsService.KEY)).thenThrow(new RedisConnectionFailureException("down"));

        assertThatCode(() -> service.refreshIfMissing()).doesNotThrowAnyException();
    }
}
