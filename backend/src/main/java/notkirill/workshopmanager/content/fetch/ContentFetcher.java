package notkirill.workshopmanager.content.fetch;

import notkirill.workshopmanager.modspace.ModspaceType;

import java.nio.file.Path;
import java.time.Instant;

public interface ContentFetcher {
    ModspaceType type();

    boolean isAvailable();

    FetchedContent fetch(String originalId, Path workDir);

    default int deleteLeftovers(String prefix, Instant olderThan) {
        return 0;
    }
}
