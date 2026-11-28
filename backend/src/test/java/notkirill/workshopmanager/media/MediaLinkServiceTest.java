package notkirill.workshopmanager.media;

import notkirill.workshopmanager.media.enums.EntityType;
import notkirill.workshopmanager.media.models.MediaLink;
import notkirill.workshopmanager.media.repositories.MediaLinkOverrideRepository;
import notkirill.workshopmanager.media.repositories.MediaLinkRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MediaLinkServiceTest {
    private static final long USER_ID = 7;
    private static final long ITEM_ID = 42;

    private MediaLinkRepository linkRepository;
    private MediaLinkOverrideRepository overrideRepository;
    private MediaLinkService service;

    @BeforeEach
    void setUp() {
        linkRepository = mock(MediaLinkRepository.class);
        overrideRepository = mock(MediaLinkOverrideRepository.class);
        service = new MediaLinkService(linkRepository, overrideRepository, mock(MediaItemService.class));
        when(overrideRepository.findByUserIdAndLinkIdIn(anyLong(), any())).thenReturn(List.of());
    }

    @Test
    void ownPreviewMarksTheSourcePreviewAsShadowed() {
        MediaLink sourcePreview = link(1, null, MediaPurposes.PREVIEW);
        MediaLink sourceShowcase = link(2, null, MediaPurposes.SHOWCASE);
        MediaLink ownPreview = link(3, USER_ID, MediaPurposes.PREVIEW);
        when(linkRepository.findVisible(EntityType.ITEM, ITEM_ID, USER_ID))
                .thenReturn(List.of(sourcePreview, sourceShowcase, ownPreview));

        List<VisibleLink> view = service.view(USER_ID, EntityType.ITEM, ITEM_ID);

        assertThat(view).extracting(entry -> entry.link().getId(), VisibleLink::shadowed)
                .containsExactlyInAnyOrder(
                        tuple(1L, true),
                        tuple(2L, false),
                        tuple(3L, false)
                );
    }

    @Test
    void sourcePreviewIsNotShadowedWithoutAnOwnPreview() {
        MediaLink sourcePreview = link(1, null, MediaPurposes.PREVIEW);
        MediaLink ownShowcase = link(2, USER_ID, MediaPurposes.SHOWCASE);
        when(linkRepository.findVisible(EntityType.ITEM, ITEM_ID, USER_ID))
                .thenReturn(List.of(sourcePreview, ownShowcase));

        List<VisibleLink> view = service.view(USER_ID, EntityType.ITEM, ITEM_ID);

        assertThat(view).noneMatch(VisibleLink::shadowed);
    }

    private static MediaLink link(long id, Long ownerUserId, String purpose) {
        MediaLink link = new MediaLink(id * 10, EntityType.ITEM, ITEM_ID, ownerUserId, null, purpose, (int) id);
        link.setId(id);
        return link;
    }
}
