package notkirill.workshopmanager.content.usage;

import notkirill.workshopmanager.content.revision.ItemContentRevisionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ContentUsageService {
    private final ItemContentRevisionRepository revisionRepository;

    @Autowired
    public ContentUsageService(ItemContentRevisionRepository revisionRepository) {
        this.revisionRepository = revisionRepository;
    }

    @Transactional(readOnly = true)
    public Totals totals() {
        return new Totals(revisionRepository.sumShared(), revisionRepository.sumUploads());
    }

    public long countRevisions() {
        return revisionRepository.count();
    }

    @Transactional(readOnly = true)
    public List<ItemBytes> biggestItems(int limit) {
        return revisionRepository.sumPerItem(PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public List<ItemBytes> perItem() {
        return revisionRepository.sumPerItem(Pageable.unpaged());
    }

    public record Totals(long sharedBytes, long uploadBytes) {
    }
}
