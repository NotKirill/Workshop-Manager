package notkirill.workshopmanager.item.organization.tag;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserTagRepository extends JpaRepository<UserTag, Long> {
    List<UserTag> findByUserIdOrderByDisplayNameAsc(long userId);

    List<UserTag> findByUserIdAndGameIdOrderByDisplayNameAsc(long userId, long gameId);

    Optional<UserTag> findByIdAndUserId(long id, long userId);

    List<UserTag> findByUserIdAndIdIn(long userId, Collection<Long> ids);

    Optional<UserTag> findByUserIdAndGameIdAndDisplayNameIgnoreCase(long userId, long gameId, String displayName);

    @Modifying
    @Query("DELETE FROM UserTag t WHERE t.userId = :userId")
    int deleteByUserId(long userId);
}
