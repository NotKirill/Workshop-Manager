package notkirill.workshopmanager.item.organization.group;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface UserGroupItemRepository extends JpaRepository<UserGroupItem, UserGroupItem.CompositeId> {
    List<UserGroupItem> findByUserGroupId(long userGroupId);

    List<UserGroupItem> findByItemPersonalMetadataId(long itemPersonalMetadataId);

    List<UserGroupItem> findByItemPersonalMetadataIdIn(Collection<Long> itemPersonalMetadataIds);

    long countByUserGroupId(long userGroupId);

    @Query("""
            SELECT new notkirill.workshopmanager.item.organization.group.GroupItemCount(g.userGroupId, COUNT(g))
            FROM UserGroupItem g
            WHERE g.userGroupId IN :groupIds
            GROUP BY g.userGroupId
            """)
    List<GroupItemCount> countByUserGroupIdIn(Collection<Long> groupIds);

    @Modifying
    @Query("DELETE FROM UserGroupItem g WHERE g.itemPersonalMetadataId IN :personalIds")
    int deleteByItemPersonalMetadataIdIn(Collection<Long> personalIds);

    @Modifying
    @Query("DELETE FROM UserGroupItem g WHERE g.userGroupId = :groupId")
    int deleteByUserGroupId(long groupId);

    @Modifying
    @Query("DELETE FROM UserGroupItem g WHERE g.userGroupId = :groupId AND g.itemPersonalMetadataId IN :personalIds")
    int deleteByUserGroupIdAndItemPersonalMetadataIdIn(long groupId, Collection<Long> personalIds);

    @Modifying
    @Query(value = """
            INSERT INTO user_group_items (user_group_id, item_personal_metadata_id)
            SELECT :groupId, p.id FROM item_metadata_personal p WHERE p.id IN (:personalIds)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    int addItems(long groupId, Collection<Long> personalIds);

    @Modifying
    @Query("DELETE FROM UserGroupItem g WHERE g.userGroupId IN (SELECT ug.id FROM UserGroup ug WHERE ug.userId = :userId)")
    int deleteAllOfUser(long userId);
}
