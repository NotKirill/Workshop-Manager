package notkirill.workshopmanager.user;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.transaction.TransactionAwareCacheDecorator;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.*;

class UserSecurityCacheTest {
    private static final long USER = 3;

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private static UserSecurityCache cacheOver(Cache target) {
        CacheManager manager = mock(CacheManager.class);
        when(manager.getCache(UserSecurityCache.NAME)).thenReturn(new TransactionAwareCacheDecorator(target));
        return new UserSecurityCache(manager);
    }

    @Test
    void evictAfterCommitSurvivesAnUnreachableCache() {
        Cache target = mock(Cache.class);
        doThrow(new IllegalStateException("redis down")).when(target).evict(USER);
        UserSecurityCache cache = cacheOver(target);
        TransactionSynchronizationManager.initSynchronization();

        cache.evict(USER);

        verify(target, never()).evict(USER);
        assertThatCode(() -> TransactionSynchronizationManager.getSynchronizations()
                .forEach(TransactionSynchronization::afterCommit)).doesNotThrowAnyException();
        verify(target).evict(USER);
    }
}
