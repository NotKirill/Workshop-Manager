package notkirill.workshopmanager.media;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ImageThumbnailsTest {
    private static byte[] png(int width, int height, int type) throws IOException {
        BufferedImage image = new BufferedImage(width, height, type);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(new Color(40, 120, 200, 180));
        graphics.fillRect(0, 0, width / 2, height);
        graphics.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static BufferedImage decode(byte[] data) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(data));
    }

    @Test
    void largeImageBecomesJpegWithinTheMaximumSide() throws IOException {
        byte[] png = png(2000, 1000, BufferedImage.TYPE_INT_RGB);

        Optional<ImageThumbnails.Thumbnail> thumbnail = ImageThumbnails.make(png);

        assertThat(thumbnail).isPresent();
        assertThat(thumbnail.get().format()).isEqualTo(ImageFormat.JPEG);
        BufferedImage image = decode(thumbnail.get().data());
        assertThat(image.getWidth()).isEqualTo(ImageThumbnails.MAX_SIDE);
        assertThat(image.getHeight()).isEqualTo(ImageThumbnails.MAX_SIDE / 2);
    }

    @Test
    void transparentImageStaysPng() throws IOException {
        byte[] png = png(800, 800, BufferedImage.TYPE_INT_ARGB);

        Optional<ImageThumbnails.Thumbnail> thumbnail = ImageThumbnails.make(png);

        assertThat(thumbnail).isPresent();
        assertThat(thumbnail.get().format()).isEqualTo(ImageFormat.PNG);
        assertThat(decode(thumbnail.get().data()).getColorModel().hasAlpha()).isTrue();
    }

    @Test
    void alphaChannelWithoutTransparentPixelsBecomesJpeg() throws IOException {
        BufferedImage image = new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.ORANGE);
        graphics.fillRect(0, 0, 800, 600);
        graphics.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);

        Optional<ImageThumbnails.Thumbnail> thumbnail = ImageThumbnails.make(out.toByteArray());

        assertThat(thumbnail).isPresent();
        assertThat(thumbnail.get().format()).isEqualTo(ImageFormat.JPEG);
    }

    @Test
    void smallImageIsNotEnlarged() throws IOException {
        byte[] png = png(100, 60, BufferedImage.TYPE_INT_RGB);

        Optional<ImageThumbnails.Thumbnail> thumbnail = ImageThumbnails.make(png);

        assertThat(thumbnail).isPresent();
        BufferedImage image = decode(thumbnail.get().data());
        assertThat(image.getWidth()).isEqualTo(100);
        assertThat(image.getHeight()).isEqualTo(60);
    }

    @Test
    void formatWithoutDecoderGivesNoThumbnail() throws IOException {
        // The JDK has no WebP decoder
        byte[] webp = "RIFF\0\0\0\0WEBPVP8 ".getBytes();

        Optional<ImageThumbnails.Thumbnail> thumbnail = ImageThumbnails.make(webp);

        assertThat(thumbnail).isEmpty();
    }
}
