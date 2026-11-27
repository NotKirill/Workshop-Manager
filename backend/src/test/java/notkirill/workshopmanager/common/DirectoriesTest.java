package notkirill.workshopmanager.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class DirectoriesTest {
    @TempDir
    Path temp;

    @Test
    void deletesEverythingInsideButNotWhatLinksPointTo() throws IOException {
        Path folder = Files.createDirectories(temp.resolve("job/steamapps/content"));
        Files.writeString(folder.resolve("mod.lua"), "x");
        Path outside = Files.writeString(temp.resolve("keep.txt"), "server file");
        Files.createSymbolicLink(folder.resolve("link.txt"), outside);

        Directories.deleteRecursively(temp.resolve("job"));

        assertThat(temp.resolve("job")).doesNotExist();
        assertThat(outside).hasContent("server file");
    }

    @Test
    void deletesOnlyOldFoldersWithThePrefix() throws IOException {
        Instant now = Instant.now();
        Path old = Files.createDirectories(temp.resolve("job-1-a"));
        Files.writeString(old.resolve("item.zip"), "x");
        Files.setLastModifiedTime(old, FileTime.from(now.minus(Duration.ofHours(3))));
        Path recent = Files.createDirectories(temp.resolve("job-2-b"));
        Path otherOld = Files.createDirectories(temp.resolve("uploads"));
        Files.setLastModifiedTime(otherOld, FileTime.from(now.minus(Duration.ofHours(3))));

        int deleted = Directories.deleteOlderThan(temp, "job-", now.minus(Duration.ofHours(2)));

        assertThat(deleted).isEqualTo(1);
        assertThat(old).doesNotExist();
        assertThat(recent).exists();
        assertThat(otherOld).exists();
        assertThat(Directories.deleteOlderThan(temp.resolve("missing"), "job-", now)).isZero();
    }
}
