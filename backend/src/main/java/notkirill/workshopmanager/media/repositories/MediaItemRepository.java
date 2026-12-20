package notkirill.workshopmanager.media.repositories;

import notkirill.workshopmanager.media.models.MediaItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaItemRepository extends JpaRepository<MediaItem, Long> {
}