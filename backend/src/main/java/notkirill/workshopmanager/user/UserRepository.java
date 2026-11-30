package notkirill.workshopmanager.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;

public interface UserRepository extends JpaRepository<User, Long> {
    long countByEnabledTrueAndApprovalPendingFalse();

    long countByTimeCreatedGreaterThanEqual(OffsetDateTime since);
}