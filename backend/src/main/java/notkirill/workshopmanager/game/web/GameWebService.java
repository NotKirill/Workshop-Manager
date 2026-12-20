package notkirill.workshopmanager.game.web;

import notkirill.workshopmanager.exception.NotFoundException;
import notkirill.workshopmanager.game.GameService;
import notkirill.workshopmanager.game.models.GameMetadata;
import notkirill.workshopmanager.game.models.GameToModspaceId;
import notkirill.workshopmanager.media.MediaPurposes;
import notkirill.workshopmanager.media.MediaService;
import notkirill.workshopmanager.media.enums.EntityType;
import notkirill.workshopmanager.security.PermissionAuthorities;
import notkirill.workshopmanager.security.UserPrincipal;
import notkirill.workshopmanager.user.permission.PermissionEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class GameWebService {
    private static final int SEARCH_LIMIT = 20;

    private final GameService gameService;
    private final MediaService mediaService;

    @Autowired
    public GameWebService(GameService gameService, MediaService mediaService) {
        this.gameService = gameService;
        this.mediaService = mediaService;
    }

    public List<GameResponse> getOfUser(long userId) {
        Map<Long, Long> counts = gameService.itemCounts(userId);
        return toResponses(gameService.getAllById(counts.keySet()), counts);
    }

    public List<GameResponse> getAll(long userId) {
        return toResponses(gameService.getAll(), gameService.itemCounts(userId));
    }

    public List<GameResponse> search(String query, long userId) {
        return toResponses(gameService.searchPickable(userId, query, SEARCH_LIMIT), gameService.itemCounts(userId));
    }

    public GameResponse getById(long id, UserPrincipal principal) {
        long userId = principal.getUserId();
        if (!PermissionAuthorities.has(principal, PermissionEnum.GAMES_MANAGE) && !gameService.isPickable(userId, id)) {
            throw new NotFoundException("GAME_NOT_FOUND", "Game not found: " + id);
        }
        GameMetadata game = gameService.requireGame(id);
        return toResponses(List.of(game), Map.of(id, gameService.itemCount(userId, id))).getFirst();
    }

    public GameResponse create(String name) {
        return toResponses(List.of(gameService.create(name)), Map.of()).getFirst();
    }

    public GameResponse rename(long id, String name) {
        return toResponses(List.of(gameService.rename(id, name)), Map.of()).getFirst();
    }

    public void addCompatibility(long sourceGameId, long targetGameId) {
        gameService.addCompatibility(sourceGameId, targetGameId);
    }

    public void removeCompatibility(long sourceGameId, long targetGameId) {
        gameService.removeCompatibility(sourceGameId, targetGameId);
    }

    private List<GameResponse> toResponses(List<GameMetadata> games, Map<Long, Long> counts) {
        List<Long> ids = games.stream().map(GameMetadata::getId).toList();
        Map<Long, List<GameToModspaceId>> mappings = gameService.modspaceIdsOf(ids);
        Map<Long, List<Long>> compatibility = gameService.compatibleGameIdsOf(ids);
        Map<Long, String> covers = mediaService.sourceImageUrls(EntityType.GAME, ids, MediaPurposes.COVER);
        List<GameResponse> result = new ArrayList<>();
        for (GameMetadata game : games) {
            List<GameResponse.ModspaceId> modspaceIds = mappings.getOrDefault(game.getId(), List.of()).stream()
                    .map(m -> new GameResponse.ModspaceId(m.getSourceModspace(), m.getExternalId()))
                    .toList();
            boolean namePending = game.getNameRequestedAt() != null;
            result.add(new GameResponse(
                    game.getId(), game.getName(), game.getSlug(), namePending, covers.get(game.getId()),
                    modspaceIds, compatibility.getOrDefault(game.getId(), List.of()),
                    counts.getOrDefault(game.getId(), 0L)
            ));
        }
        return result;
    }
}
