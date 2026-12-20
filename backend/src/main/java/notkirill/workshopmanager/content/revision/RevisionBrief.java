package notkirill.workshopmanager.content.revision;

import java.time.OffsetDateTime;

public record RevisionBrief(long internalId, long revisionCount, OffsetDateTime latestCreatedAt) {
}
