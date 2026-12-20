package notkirill.workshopmanager.modspace.steam.repositories;

import notkirill.workshopmanager.modspace.steam.models.SteamWorkshopItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SteamWorkshopItemRepository extends JpaRepository<SteamWorkshopItem, Long> {
    Optional<SteamWorkshopItem> findByPublishedFileId(String publishedFileId);

    List<SteamWorkshopItem> findByPublishedFileIdIn(Collection<String> publishedFileIds);
}
