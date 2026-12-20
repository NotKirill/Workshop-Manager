package notkirill.workshopmanager.content.revision;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ItemContentRepository extends JpaRepository<ItemContent, Long> {
    Optional<ItemContent> findByInternalMetadataId(long internalMetadataId);

    List<ItemContent> findByInternalMetadataIdIn(Collection<Long> internalMetadataIds);
}