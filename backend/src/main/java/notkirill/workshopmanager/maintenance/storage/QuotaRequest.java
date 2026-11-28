package notkirill.workshopmanager.maintenance.storage;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.PositiveOrZero;

public record QuotaRequest(
        @JsonProperty("max_bytes") @PositiveOrZero Long maxBytes
) {
}
