package notkirill.workshopmanager.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.Collection;

public interface UserRepository extends JpaRepository<User, Long> {
    long countByEnabledTrueAndApprovalPendingFalse();

    long countByTimeCreatedGreaterThanEqual(OffsetDateTime since);

    long countByApprovalPendingTrue();

    @Query(value = """
            SELECT EXISTS(SELECT 1 FROM users u
                          WHERE u.id IN (:userIds) AND CAST(:permission AS user_permission) = ANY(u.permissions))
            """, nativeQuery = true)
    boolean existsWithPermission(Collection<Long> userIds, String permission);
}