package notkirill.workshopmanager.media;

import notkirill.workshopmanager.exception.NotFoundException;
import notkirill.workshopmanager.media.models.MediaFile;
import notkirill.workshopmanager.media.repositories.MediaEmbedRepository;
import notkirill.workshopmanager.media.repositories.MediaFileRepository;
import notkirill.workshopmanager.media.repositories.MediaItemRepository;
import notkirill.workshopmanager.security.SignedUrlService;
import notkirill.workshopmanager.storage.ObjectStorage;
import notkirill.workshopmanager.storage.StoredObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class MediaItemServiceThumbnailTest {
    private static final long MEDIA_ID = 5;
    private static final String ORIGINAL_KEY = "media/5/preview.png";

    private MediaFileRepository fileRepository;
    private ObjectStorage storage;
    private SignedUrlService signedUrlService;
    private MediaItemService service;

    @BeforeEach
    void setUp() {
        fileRepository = mock(MediaFileRepository.class);
        storage = mock(ObjectStorage.class);
        signedUrlService = mock(SignedUrlService.class);
        service = new MediaItemService(
                mock(MediaItemRepository.class), fileRepository, mock(MediaEmbedRepository.class), storage,
                signedUrlService, mock(MediaProperties.class), mock(PlatformTransactionManager.class)
        );
        when(signedUrlService.verify(eq("media:" + MEDIA_ID), anyLong(), anyString())).thenReturn(true);
    }

    @Test
    void firstRequestStoresAndRecordsTheThumbnail() throws IOException {
        byte[] original = png(1600, 900);
        MediaFile file = new MediaFile(MEDIA_ID, null, original.length, "preview.png", ORIGINAL_KEY);
        when(fileRepository.findById(MEDIA_ID)).thenReturn(Optional.of(file));
        when(storage.get(ORIGINAL_KEY)).thenReturn(new ByteArrayInputStream(original));
        when(storage.get("media/5/thumbnail.jpg")).thenReturn(InputStream.nullInputStream());

        StoredObject thumbnail = service.openThumbnail(MEDIA_ID, 0, "sig");

        verify(storage).put(eq("media/5/thumbnail.jpg"), any(InputStream.class), anyLong(), eq("image/jpeg"));
        assertThat(file.getThumbnailS3Key()).isEqualTo("media/5/thumbnail.jpg");
        assertThat(thumbnail.contentType()).isEqualTo("image/jpeg");
        assertThat(thumbnail.size()).isLessThan(original.length);
    }

    @Test
    void undecodableOriginalServesAsItsOwnThumbnail() {
        byte[] original = "RIFF\0\0\0\0WEBPVP8 ".getBytes();
        MediaFile file = new MediaFile(MEDIA_ID, null, original.length, "preview.webp", "media/5/preview.webp");
        when(fileRepository.findById(MEDIA_ID)).thenReturn(Optional.of(file));
        when(storage.get("media/5/preview.webp"))
                .thenReturn(new ByteArrayInputStream(original), new ByteArrayInputStream(original));

        StoredObject thumbnail = service.openThumbnail(MEDIA_ID, 0, "sig");

        verify(storage, never()).put(anyString(), any(InputStream.class), anyLong(), anyString());
        assertThat(file.getThumbnailS3Key()).isEqualTo("media/5/preview.webp");
        assertThat(thumbnail.contentType()).isEqualTo("image/webp");
    }

    @Test
    void recordedThumbnailIsServedWithoutDecoding() {
        MediaFile file = new MediaFile(MEDIA_ID, null, 900_000, "preview.png", ORIGINAL_KEY);
        file.setThumbnail("media/5/thumbnail.jpg", 30_000);
        when(fileRepository.findById(MEDIA_ID)).thenReturn(Optional.of(file));
        when(storage.get("media/5/thumbnail.jpg")).thenReturn(InputStream.nullInputStream());

        StoredObject thumbnail = service.openThumbnail(MEDIA_ID, 0, "sig");

        verify(storage, never()).get(ORIGINAL_KEY);
        assertThat(thumbnail.size()).isEqualTo(30_000);
    }

    @Test
    void thumbnailWithoutRecordedSizeIsMadeAgain() throws IOException {
        byte[] original = png(1600, 900);
        MediaFile file = new MediaFile(MEDIA_ID, null, original.length, "preview.png", ORIGINAL_KEY);
        ReflectionTestUtils.setField(file, "thumbnailS3Key", "media/5/thumbnail.jpg");
        when(fileRepository.findById(MEDIA_ID)).thenReturn(Optional.of(file));
        when(storage.get(ORIGINAL_KEY)).thenReturn(new ByteArrayInputStream(original));
        when(storage.get("media/5/thumbnail.jpg")).thenReturn(InputStream.nullInputStream());

        StoredObject thumbnail = service.openThumbnail(MEDIA_ID, 0, "sig");

        assertThat(file.getThumbnailSize()).isNotNull();
        assertThat(thumbnail.size()).isEqualTo(file.getThumbnailSize());
    }

    @Test
    void invalidSignatureIsRejected() {
        when(signedUrlService.verify(anyString(), anyLong(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> service.openThumbnail(MEDIA_ID, 0, "forged"))
                .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(storage);
    }

    private static byte[] png(int width, int height) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        // Noise, so the PNG is big like a real screenshot
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setRGB(x, y, (int) ((x * 7919L + y * 104729L) & 0xFFFFFF));
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
