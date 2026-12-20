package notkirill.workshopmanager.security.auth.limit;

import notkirill.workshopmanager.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.net.InetAddress;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class SignInFailureLimiterTest {
    private static final String KEY = "sign-in-failures:4:203.0.113.7";

    private StringRedisTemplate redis;
    private ValueOperations<String, String> values;
    private final InetAddress address = InetAddress.ofLiteral("203.0.113.7");
    private SignInFailureLimiter limiter;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        limiter = new SignInFailureLimiter(redis, new SignInLimitProperties(20, Duration.ofHours(1)));
    }

    @Test
    void networkAtTheCapIsRefused() {
        when(values.get(KEY)).thenReturn("20");

        assertThatThrownBy(() -> limiter.requireAllowed(address))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getCode()).isEqualTo("SIGN_IN_LIMIT");
                    assertThat(e.getStatus().value()).isEqualTo(429);
                });
    }

    @Test
    void networkBelowTheCapOrUnknownPasses() {
        when(values.get(KEY)).thenReturn("19", (String) null);

        assertThatCode(() -> limiter.requireAllowed(address)).doesNotThrowAnyException();
        assertThatCode(() -> limiter.requireAllowed(address)).doesNotThrowAnyException();
    }

    @Test
    void unreachableRedisLetsThePasswordCheckRun() {
        when(values.get(KEY)).thenThrow(new RedisConnectionFailureException("down"));

        assertThatCode(() -> limiter.requireAllowed(address)).doesNotThrowAnyException();
    }

    @Test
    void unreachableRedisSkipsCountingTheFailure() {
        when(values.increment(KEY)).thenThrow(new RedisConnectionFailureException("down"));

        assertThatCode(() -> limiter.recordFailure(address)).doesNotThrowAnyException();
    }

    @Test
    void firstFailureStartsTheWindow() {
        when(values.increment(KEY)).thenReturn(1L);

        limiter.recordFailure(address);

        verify(redis).expire(KEY, Duration.ofHours(1));
    }

    @Test
    void laterFailuresKeepTheWindow() {
        when(values.increment(KEY)).thenReturn(5L);
        when(redis.getExpire(KEY)).thenReturn(1200L);

        limiter.recordFailure(address);

        verify(redis, never()).expire(anyString(), any(Duration.class));
    }

    @Test
    void counterWithoutExpiryGetsOne() {
        when(values.increment(KEY)).thenReturn(5L);
        when(redis.getExpire(KEY)).thenReturn(-1L);

        limiter.recordFailure(address);

        verify(redis).expire(KEY, Duration.ofHours(1));
    }

    @Test
    void ipv4CountsAlone() {
        assertThat(SignInFailureLimiter.networkOf(InetAddress.ofLiteral("198.51.100.23"))).isEqualTo("4:198.51.100.23");
    }

    @Test
    void ipv6CountsByItsSlash64() {
        String first = SignInFailureLimiter.networkOf(InetAddress.ofLiteral("2001:db8:1234:5678:aaaa::1"));
        String second = SignInFailureLimiter.networkOf(InetAddress.ofLiteral("2001:db8:1234:5678:ffff:eeee:dddd:2"));
        String otherNetwork = SignInFailureLimiter.networkOf(InetAddress.ofLiteral("2001:db8:1234:5679::1"));

        assertThat(first).isEqualTo("6:20010db812345678").isEqualTo(second);
        assertThat(otherNetwork).isNotEqualTo(first);
    }

    @Test
    void ipv4WrittenAsIpv6CountsAsIpv4() {
        assertThat(SignInFailureLimiter.networkOf(InetAddress.ofLiteral("::ffff:198.51.100.23"))).isEqualTo("4:198.51.100.23");
    }
}
