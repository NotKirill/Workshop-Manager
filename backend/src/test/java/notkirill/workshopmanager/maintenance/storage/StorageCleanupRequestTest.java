package notkirill.workshopmanager.maintenance.storage;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StorageCleanupRequestTest {
    @Test
    void requestWithoutAnyFilterIsRejected() {
        StorageCleanupRequest request = new StorageCleanupRequest(
                StorageCleanupRequest.Kind.SHARED, null, null, null, null, null, null, null);

        assertThat(request.isFiltered()).isFalse();
    }

    @Test
    void userFilterIsOnlyForUploads() {
        StorageCleanupRequest shared = new StorageCleanupRequest(
                StorageCleanupRequest.Kind.SHARED, null, null, 3L, null, null, null, null);
        StorageCleanupRequest uploads = new StorageCleanupRequest(
                StorageCleanupRequest.Kind.UPLOADS, null, null, 3L, null, null, null, null);

        assertThat(shared.isFilterOfKind()).isFalse();
        assertThat(uploads.isFilterOfKind()).isTrue();
    }

    @Test
    void unkeptFilterIsOnlyForSharedBackups() {
        StorageCleanupRequest uploads = new StorageCleanupRequest(
                StorageCleanupRequest.Kind.UPLOADS, null, null, null, null, null, true, null);

        assertThat(uploads.isFilterOfKind()).isFalse();
    }
}
