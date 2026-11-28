package notkirill.workshopmanager.content.web;

import notkirill.workshopmanager.content.ContentQuotaService;
import notkirill.workshopmanager.security.UserPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StorageUsageController {
    private final ContentQuotaService quotaService;

    @Autowired
    public StorageUsageController(ContentQuotaService quotaService) {
        this.quotaService = quotaService;
    }

    @GetMapping("/api/users/me/storage")
    public StorageUsageResponse myStorage(@AuthenticationPrincipal UserPrincipal principal) {
        ContentQuotaService.Usage usage = quotaService.usage(principal.getUserId());
        return new StorageUsageResponse(usage.uploadBytes(), usage.keptBytes(), usage.droppedBytes(), usage.used(),
                                        usage.quotaBytes());
    }
}
