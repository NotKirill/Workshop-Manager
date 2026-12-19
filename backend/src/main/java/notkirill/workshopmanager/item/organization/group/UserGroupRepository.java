package notkirill.workshopmanager.item.organization.group;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserGroupRepository extends JpaRepository<UserGroup, Long> {
    List<UserGroup> findByUserIdOrderByNameAsc(long userId);

    List<UserGroup> findByUserIdAndGameIdOrderByNameAsc(long userId, long gameId);

    Optional<UserGroup> findByIdAndUserId(long id, long userId);

    List<UserGroup> findByUserIdAndIdIn(long userId, Collection<Long> ids);

    Optional<UserGroup> findByUserIdAndGameIdAndNameIgnoreCase(long userId, long gameId, String name);

    List<UserGroup> findByUserIdAndNameIgnoreCase(long userId, String name);

    @Modifying
    @Query("DELETE FROM UserGroup g WHERE g.userId = :userId")
    int deleteByUserId(long userId);
}
