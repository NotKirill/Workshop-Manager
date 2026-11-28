package notkirill.workshopmanager.maintenance.storage;

import jakarta.validation.Valid;
import notkirill.workshopmanager.security.UserPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/storage")
@PreAuthorize("hasAuthority('CONTENT_MANAGE')")
public class StorageAdminController {
    private final StorageAdminWebService storageWebService;

    @Autowired
    public StorageAdminController(StorageAdminWebService storageWebService) {
        this.storageWebService = storageWebService;
    }

    @GetMapping
    public StorageOverviewResponse overview() {
        return storageWebService.overview();
    }

    @GetMapping("/users")
    public List<UserStorageResponse> users() {
        return storageWebService.users();
    }

    @PutMapping("/users/{userId}/quota")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setQuota(@PathVariable long userId, @Valid @RequestBody QuotaRequest request) {
        storageWebService.setQuota(userId, request);
    }

    @GetMapping("/items")
    public List<ItemStorageResponse> biggestItems() {
        return storageWebService.biggestItems();
    }

    @GetMapping("/games")
    public List<GameStorageResponse> games() {
        return storageWebService.games();
    }

    @PostMapping("/cleanup/preview")
    public StorageCleanupResponse previewCleanup(@Valid @RequestBody StorageCleanupRequest request) {
        return storageWebService.previewCleanup(request);
    }

    @PostMapping("/cleanup")
    public StorageCleanupResponse runCleanup(@Valid @RequestBody StorageCleanupRequest request,
                                             @AuthenticationPrincipal UserPrincipal principal) {
        return storageWebService.runCleanup(request, principal.getUserId());
    }

    @PostMapping("/items/{internalId}/auto-backup/disable")
    public Map<String, Integer> disableAutoBackup(@PathVariable long internalId) {
        return Map.of("updated", storageWebService.disableAutoBackup(internalId));
    }
}
