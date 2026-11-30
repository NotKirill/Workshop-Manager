package notkirill.workshopmanager.content.web;

import notkirill.workshopmanager.content.usage.ContentQuotaService;
import notkirill.workshopmanager.security.UserPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ContentUsageController {
    private final ContentQuotaService quotaService;

    @Autowired
    public ContentUsageController(ContentQuotaService quotaService) {
        this.quotaService = quotaService;
    }

    @GetMapping("/api/users/me/storage")
    public ContentUsageResponse myStorage(@AuthenticationPrincipal UserPrincipal principal) {
        ContentQuotaService.Usage usage = quotaService.usage(principal.getUserId());
        return new ContentUsageResponse(
                usage.uploadBytes(), usage.keptBytes(), usage.droppedBytes(),
                usage.mediaBytes(), usage.used(), usage.quotaBytes()
        );
    }
}
