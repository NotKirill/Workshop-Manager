package notkirill.workshopmanager.maintenance.storage;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record StorageCleanupRequest(
        @JsonProperty("kind") @NotNull Kind kind,
        @JsonProperty("internal_id") Long internalId,
        @JsonProperty("game_id") Long gameId,
        @JsonProperty("user_id") Long userId,
        @JsonProperty("older_than_days") @Positive Integer olderThanDays,
        @JsonProperty("larger_than_bytes") @PositiveOrZero Long largerThanBytes,
        @JsonProperty("unkept_only") Boolean unkeptOnly,
        @JsonProperty("keep_latest") @Min(0) Integer keepLatest
) {
    public StorageCleanupRequest {
        if (unkeptOnly == null) {
            unkeptOnly = false;
        }
    }

    @AssertTrue(message = "at least one filter is required")
    public boolean isFiltered() {
        return internalId != null || gameId != null || userId != null || olderThanDays != null
                || largerThanBytes != null || unkeptOnly || keepLatest != null;
    }

    @AssertTrue(message = "user_id works only for uploads, unkept_only only for shared backups")
    public boolean isFilterOfKind() {
        return kind == Kind.UPLOADS ? !unkeptOnly : userId == null;
    }

    public enum Kind {
        SHARED, UPLOADS
    }
}
