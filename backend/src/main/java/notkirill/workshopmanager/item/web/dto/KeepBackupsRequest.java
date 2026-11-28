package notkirill.workshopmanager.item.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record KeepBackupsRequest(
        @JsonProperty("keep_backups") @NotNull Boolean keepBackups
) {
}
