package notkirill.workshopmanager.item.personal;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ItemMetadataPersonalTest {
    @Test
    void turningAutoBackupOnKeepsTheBackups() {
        ItemMetadataPersonal personal = new ItemMetadataPersonal(1, 2, null, null, null, false);

        personal.setAutoBackup(true);

        assertThat(personal.isKeepBackups()).isTrue();
    }

    @Test
    void turningAutoBackupOffStillKeepsWhatIsStored() {
        ItemMetadataPersonal personal = new ItemMetadataPersonal(1, 2, null, null, null, true);

        personal.setAutoBackup(false);

        assertThat(personal.isKeepBackups()).isTrue();
    }

    @Test
    void droppingTheBackupsStopsAutoBackup() {
        ItemMetadataPersonal personal = new ItemMetadataPersonal(1, 2, null, null, null, true);

        personal.setKeepBackups(false);

        assertThat(personal.isAutoBackup()).isFalse();
    }
}
