package notkirill.workshopmanager.item.organization.tag;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface UserItemTagRepository extends JpaRepository<UserItemTag, UserItemTag.CompositeId> {
    List<UserItemTag> findByTagId(long tagId);

    List<UserItemTag> findByItemPersonalMetadataId(long itemPersonalMetadataId);

    List<UserItemTag> findByItemPersonalMetadataIdIn(Collection<Long> itemPersonalMetadataIds);

    long countByTagId(long tagId);

    @Query("""
            SELECT new notkirill.workshopmanager.item.organization.tag.TagItemCount(t.tagId, COUNT(t))
            FROM UserItemTag t
            WHERE t.tagId IN :tagIds
            GROUP BY t.tagId
            """)
    List<TagItemCount> countByTagIdIn(Collection<Long> tagIds);

    @Modifying
    @Query("DELETE FROM UserItemTag t WHERE t.itemPersonalMetadataId IN :personalIds")
    int deleteByItemPersonalMetadataIdIn(Collection<Long> personalIds);

    @Modifying
    @Query("DELETE FROM UserItemTag t WHERE t.tagId = :tagId")
    int deleteByTagId(long tagId);

    @Modifying
    @Query("DELETE FROM UserItemTag t WHERE t.tagId = :tagId AND t.itemPersonalMetadataId IN :personalIds")
    int deleteByTagIdAndItemPersonalMetadataIdIn(long tagId, Collection<Long> personalIds);

    @Modifying
    @Query(value = """
            INSERT INTO user_item_tags (tag_id, item_personal_metadata_id)
            SELECT :tagId, p.id FROM item_metadata_personal p WHERE p.id IN (:personalIds)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    int addItems(long tagId, Collection<Long> personalIds);

    @Modifying
    @Query("DELETE FROM UserItemTag t WHERE t.tagId IN (SELECT tag.id FROM UserTag tag WHERE tag.userId = :userId)")
    int deleteAllOfUser(long userId);
}
