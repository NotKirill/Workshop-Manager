package notkirill.workshopmanager.security.auth.limit;

import notkirill.workshopmanager.ratelimit.exception.RateLimitExceededException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.HexFormat;

@Component
public class SignInFailureLimiter {
    private static final String KEY_PREFIX = "sign-in-failures:";
    private static final Logger log = LoggerFactory.getLogger(SignInFailureLimiter.class);

    private final StringRedisTemplate redis;
    private final SignInLimitProperties properties;

    @Autowired
    public SignInFailureLimiter(StringRedisTemplate redis, SignInLimitProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    private static String key(InetAddress address) {
        return KEY_PREFIX + networkOf(address);
    }

    static String networkOf(InetAddress ip) {
        if (ip instanceof Inet4Address) {
            return "4:" + ip.getHostAddress();
        }
        return "6:" + HexFormat.of().formatHex(ip.getAddress(), 0, 8);
    }

    public void requireAllowed(InetAddress address) {
        String count;
        try {
            count = redis.opsForValue().get(key(address));
        } catch (DataAccessException e) {
            log.warn("Sign-in failure cap unavailable, password check not limited: {}", e.getMessage());
            return;
        }
        if (count != null && Long.parseLong(count) >= properties.max()) {
            throw new RateLimitExceededException(
                    "SIGN_IN_LIMIT",
                    "Too many wrong passwords from this network, try again later"
            );
        }
    }

    public void recordFailure(InetAddress address) {
        String key = key(address);
        try {
            Long count = redis.opsForValue().increment(key);
            if (Long.valueOf(1).equals(count) || redis.getExpire(key) < 0) {
                redis.expire(key, properties.window());
            }
        } catch (DataAccessException e) {
            log.warn("Sign-in failure cap unavailable, failure not counted: {}", e.getMessage());
        }
    }
}
