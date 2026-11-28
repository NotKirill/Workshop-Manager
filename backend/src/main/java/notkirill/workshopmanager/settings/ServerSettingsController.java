package notkirill.workshopmanager.settings;

import notkirill.workshopmanager.content.ContentProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ServerSettingsController {
    private final ContentProperties contentProperties;

    @Autowired
    public ServerSettingsController(ContentProperties contentProperties) {
        this.contentProperties = contentProperties;
    }

    @GetMapping("/api/settings")
    public ServerSettingsResponse settings() {
        return new ServerSettingsResponse(
                contentProperties.autoBackupEnabled(), contentProperties.limits().maxRevisions()
        );
    }
}
