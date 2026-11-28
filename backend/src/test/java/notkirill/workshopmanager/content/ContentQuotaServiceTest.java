package notkirill.workshopmanager.content;

import notkirill.workshopmanager.content.models.ContentQuota;
import notkirill.workshopmanager.content.models.ItemBytes;
import notkirill.workshopmanager.content.orphan.ContentOrphanService;
import notkirill.workshopmanager.content.repositories.ContentQuotaRepository;
import notkirill.workshopmanager.content.repositories.ContentUploadRepository;
import notkirill.workshopmanager.content.repositories.ItemContentRevisionRepository;
import notkirill.workshopmanager.exception.ForbiddenException;
import notkirill.workshopmanager.item.personal.PersonalItemService;
import notkirill.workshopmanager.storage.UserBytes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ContentQuotaServiceTest {
    private static final long USER = 7;
    private static final long DEFAULT_QUOTA = 1000;

    private ContentQuotaRepository quotaRepository;
    private ItemContentRevisionRepository revisionRepository;
    private ContentUploadRepository uploadRepository;
    private PersonalItemService personalService;
    private ContentOrphanService orphanService;
    private ContentQuotaService service;

    @BeforeEach
    void setUp() {
        quotaRepository = mock(ContentQuotaRepository.class);
        revisionRepository = mock(ItemContentRevisionRepository.class);
        uploadRepository = mock(ContentUploadRepository.class);
        personalService = mock(PersonalItemService.class);
        orphanService = mock(ContentOrphanService.class);
        ContentProperties properties = new ContentProperties(
                null, null, null, null, null, null, null,
                new ContentProperties.Limits(DataSize.ofGigabytes(4), (short) 50, DataSize.ofBytes(DEFAULT_QUOTA))
        );
        service = new ContentQuotaService(quotaRepository, revisionRepository, uploadRepository, personalService,
                                          orphanService, properties);
        when(quotaRepository.findById(USER)).thenReturn(Optional.empty());
    }

    @Test
    void usageCountsUploadsAndKeptSharedBackupsAgainstTheDefaultQuota() {
        when(revisionRepository.sumUploadedBy(USER)).thenReturn(300L);
        keeps(200L);

        ContentQuotaService.Usage usage = service.usage(USER);

        assertThat(usage.used()).isEqualTo(500);
        assertThat(usage.quotaBytes()).isEqualTo(DEFAULT_QUOTA);
    }

    @Test
    void openUploadsReserveTheirDeclaredSize() {
        when(revisionRepository.sumUploadedBy(USER)).thenReturn(300L);
        when(uploadRepository.sumDeclaredSizes(USER)).thenReturn(600L);

        assertThat(service.hasRoom(USER, 100)).isTrue();
        assertThat(service.hasRoom(USER, 101)).isFalse();
    }

    @Test
    void customQuotaReplacesTheDefault() {
        when(quotaRepository.findById(USER)).thenReturn(Optional.of(new ContentQuota(USER, 5000)));
        keeps(4000L);

        assertThat(service.hasRoom(USER, 1000)).isTrue();
    }

    @Test
    void fullStorageRefusesNewBackups() {
        keeps(DEFAULT_QUOTA);

        assertThatThrownBy(() -> service.requireUnderQuota(USER))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("full");
    }

    @Test
    void zeroQuotaMeansNoBackups() {
        when(quotaRepository.findById(USER)).thenReturn(Optional.of(new ContentQuota(USER, 0)));

        assertThatThrownBy(() -> service.requireUnderQuota(USER)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void usagePerUserFillsMissingUsersWithZeroAndDefaults() {
        when(revisionRepository.sumUploadedPerUser()).thenReturn(List.of(new UserBytes(USER, 10)));
        when(revisionRepository.sumSharedPerItem()).thenReturn(
                List.of(new ItemBytes(1, 15, 1), new ItemBytes(2, 5, 1), new ItemBytes(3, 100, 1)));
        when(personalService.findKeptPerUser()).thenReturn(Map.of(USER, List.of(1L, 2L)));
        when(orphanService.droppedPerUser()).thenReturn(Map.of(USER, List.of(3L)));
        when(quotaRepository.findAll()).thenReturn(List.of(new ContentQuota(USER, 99)));

        Map<Long, ContentQuotaService.Usage> usage = service.usagePerUser(List.of(USER, 8L));

        assertThat(usage.get(USER)).isEqualTo(new ContentQuotaService.Usage(10, 20, 100, 99));
        assertThat(usage.get(8L)).isEqualTo(new ContentQuotaService.Usage(0, 0, 0, DEFAULT_QUOTA));
    }

    @Test
    void droppedBackupsKeepCountingUntilDeleted() {
        when(orphanService.droppedBy(USER)).thenReturn(List.of(2L));
        when(revisionRepository.sumSharedOf(List.of(2L))).thenReturn(DEFAULT_QUOTA);

        assertThat(service.usage(USER).droppedBytes()).isEqualTo(DEFAULT_QUOTA);
        assertThatThrownBy(() -> service.requireUnderQuota(USER)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void nullQuotaGoesBackToTheDefault() {
        service.setQuota(USER, null);

        verify(quotaRepository).deleteById(USER);
        verify(quotaRepository, never()).save(any());
    }

    private void keeps(long sharedBytes) {
        when(personalService.findKeptOf(USER)).thenReturn(List.of(1L));
        when(revisionRepository.sumSharedOf(List.of(1L))).thenReturn(sharedBytes);
    }
}
