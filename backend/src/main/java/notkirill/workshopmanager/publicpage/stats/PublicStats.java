package notkirill.workshopmanager.publicpage.stats;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.annotation.Nullable;

import java.time.OffsetDateTime;

// Rounded counts; null = fewer than 10
public record PublicStats(
        // Accounts that can sign in
        @JsonProperty("users") @Nullable Long users,
        // Distinct items kept by anyone
        @JsonProperty("items") @Nullable Long items,
        @JsonProperty("steam_items") @Nullable Long steamItems,
        @JsonProperty("local_items") @Nullable Long localItems,
        // Items in all libraries together (the same item in two libraries counts twice)
        @JsonProperty("library_entries") @Nullable Long libraryEntries,
        @JsonProperty("games") @Nullable Long games,
        @JsonProperty("backup_bytes") @Nullable Long backupBytes,
        @JsonProperty("backup_revisions") @Nullable Long backupRevisions,
        @JsonProperty("computed_at") OffsetDateTime computedAt
) {
}
