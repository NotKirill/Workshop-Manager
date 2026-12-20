package notkirill.workshopmanager.game;

import notkirill.workshopmanager.exception.NotFoundException;
import notkirill.workshopmanager.game.models.GameMetadata;
import notkirill.workshopmanager.game.repositories.GameCompatibilityRepository;
import notkirill.workshopmanager.game.repositories.GameMetadataRepository;
import notkirill.workshopmanager.game.repositories.GameToModspaceIdRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class GameServicePickableTest {
    private static final long USER_ID = 7;
    private static final long GAME_ID = 12;

    private GameMetadataRepository gameRepository;
    private GameService service;

    @BeforeEach
    void setUp() {
        gameRepository = mock(GameMetadataRepository.class);
        service = new GameService(gameRepository, mock(GameToModspaceIdRepository.class),
                mock(GameCompatibilityRepository.class), mock(GameItemCountDao.class));
        when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(new GameMetadata("Someone's game")));
    }

    @Test
    void otherUsersOwnGameIsNotFound() {
        when(gameRepository.isPickable(USER_ID, GAME_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.requirePickable(USER_ID, GAME_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void pickableGameIsReturned() {
        when(gameRepository.isPickable(USER_ID, GAME_ID)).thenReturn(true);

        GameMetadata game = service.requirePickable(USER_ID, GAME_ID);

        assertThat(game.getName()).isEqualTo("Someone's game");
    }

    @Test
    void noGameIdsMeansNoQuery() {
        List<GameMetadata> games = service.getAllById(List.of());

        assertThat(games).isEmpty();
        verifyNoInteractions(gameRepository);
    }

    @Test
    void searchEscapesLikeWildcardsAndPassesTheExactName() {
        service.searchPickable(USER_ID, "  50%_Mods ", 20);

        verify(gameRepository).searchPickable(eq(USER_ID), eq("%50\\%\\_mods%"), eq("50%_mods"), any(Pageable.class));
    }
}
