package notkirill.workshopmanager.publicpage.stats;

import notkirill.workshopmanager.content.usage.ContentUsageService;
import notkirill.workshopmanager.item.enums.ItemLifecycleState;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.item.shared.ItemInternalService;
import notkirill.workshopmanager.modspace.ModspaceType;
import notkirill.workshopmanager.publicpage.PublicPageProperties;
import notkirill.workshopmanager.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Optional;

@Service
public class PublicStatsService {
    static final String KEY = "public:stats";
    private static final Logger log = LoggerFactory.getLogger(PublicStatsService.class);
    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private final UserService userService;
    private final ItemInternalService internalService;
    private final PersonalItemService personalItemService;
    private final ContentUsageService usageService;
    private final StringRedisTemplate redis;
    private final PublicPageProperties properties;
    private final Clock clock;

    @Autowired
    public PublicStatsService(UserService userService, ItemInternalService internalService,
                              PersonalItemService personalItemService, ContentUsageService usageService,
                              StringRedisTemplate redis, PublicPageProperties properties, Clock clock) {
        this.userService = userService;
        this.internalService = internalService;
        this.personalItemService = personalItemService;
        this.usageService = usageService;
        this.redis = redis;
        this.properties = properties;
        this.clock = clock;
    }

    public PublicStats refresh() {
        ContentUsageService.Totals storage = usageService.totals();
        PublicStats stats = new PublicStats(
                StatsRounding.roundDown(userService.countActive()),
                StatsRounding.roundDown(internalService.countByLifecycleState(ItemLifecycleState.ACTIVE)),
                StatsRounding.roundDown(internalService.countActive(ModspaceType.STEAM)),
                StatsRounding.roundDown(internalService.countActive(ModspaceType.LOCAL)),
                StatsRounding.roundDown(personalItemService.countAll()),
                StatsRounding.roundDown(internalService.countGamesWithActiveItems()),
                StatsRounding.roundDown(storage.sharedBytes() + storage.uploadBytes()),
                StatsRounding.roundDown(usageService.countRevisions()),
                OffsetDateTime.now(clock)
        );
        redis.opsForValue().set(
                KEY, JSON_MAPPER.writeValueAsString(stats),
                properties.stats().interval().multipliedBy(2)
        );
        return stats;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void refreshIfMissing() {
        if (!properties.statsEnabled()) {
            return;
        }
        try {
            if (!Boolean.TRUE.equals(redis.hasKey(KEY))) {
                refresh();
            }
        } catch (RuntimeException e) {
            log.warn("Public stats not counted at start: {}", e.getMessage());
        }
    }

    public Optional<PublicStats> find() {
        try {
            String json = redis.opsForValue().get(KEY);
            return json == null ? Optional.empty() : Optional.of(JSON_MAPPER.readValue(json, PublicStats.class));
        } catch (RuntimeException e) {
            log.warn("Public stats unavailable: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
