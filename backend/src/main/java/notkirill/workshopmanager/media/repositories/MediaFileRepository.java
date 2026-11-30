package notkirill.workshopmanager.media.repositories;

import notkirill.workshopmanager.media.models.MediaFile;
import notkirill.workshopmanager.storage.UserBytes;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {
    Optional<MediaFile> findBySourceVersion(String sourceVersion);

    @Query("""
            SELECT COALESCE(SUM(f.fileSize), 0) FROM MediaFile f, MediaItem m
            WHERE m.id = f.mediaItemId AND m.ownerUserId IS NULL
            """)
    long sumSourceBytes();

    @Query("""
            SELECT COALESCE(SUM(f.fileSize), 0) FROM MediaFile f, MediaItem m
            WHERE m.id = f.mediaItemId AND m.ownerUserId IS NOT NULL
            """)
    long sumOwnBytes();

    @Query("""
            SELECT COALESCE(SUM(f.fileSize), 0) FROM MediaFile f, MediaItem m
            WHERE m.id = f.mediaItemId AND m.ownerUserId = :userId
            """)
    long sumOwnedBy(long userId);

    @Query("""
            SELECT new notkirill.workshopmanager.storage.UserBytes(m.ownerUserId, SUM(f.fileSize))
            FROM MediaFile f, MediaItem m
            WHERE m.id = f.mediaItemId AND m.ownerUserId IS NOT NULL
            GROUP BY m.ownerUserId
            """)
    List<UserBytes> sumOwnPerUser();
}
