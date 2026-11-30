package notkirill.workshopmanager.security.auth.registration;

import java.util.Set;

final class ReservedUsernames {
    private static final Set<String> NAMES = Set.of(
            "admin", "administrator", "root", "system", "sysadmin", "support", "help", "moderator", "mod",
            "staff", "owner", "security", "steam", "valve", "workshop", "workshop-manager", "workshopmanager",
            "api", "null", "undefined", "anonymous", "guest", "user", "test"
    );

    private ReservedUsernames() {
    }

    static boolean isReserved(String normalizedUsername) {
        return NAMES.contains(normalizedUsername);
    }
}
