package notkirill.workshopmanager.modspace;

import notkirill.workshopmanager.game.models.GameMetadata;
import notkirill.workshopmanager.item.enums.ItemKind;

import java.time.OffsetDateTime;

public record SourceItem(
        ModspaceType modspace,
        String originalId,
        boolean available,
        boolean hidden,
        ItemKind kind,
        long gameId,
        String title,
        String description,
        Long authorId,
        Long fileSize,
        OffsetDateTime timeCreated,
        OffsetDateTime timeUpdated,
        boolean dependenciesChanged,
        boolean mediaChanged
) {
    public static SourceItem unavailable(ModspaceType modspace, String originalId) {
        return new SourceItem(
                modspace, originalId, false, false, ItemKind.ITEM, GameMetadata.UNKNOWN_ID, null, null, null, null,
                null, null, false, false
        );
    }
}
