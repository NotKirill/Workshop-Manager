package notkirill.workshopmanager.security.auth.registration;

import java.util.Set;

public final class ReservedUsernames {
    private static final Set<String> NAMES = Set.of(
            "admin", "administrator", "root", "system", "sysadmin", "support", "help", "moderator", "mod",
            "staff", "owner", "security", "steam", "valve", "workshop", "workshop-manager", "workshopmanager",
            "api", "null", "undefined", "anonymous", "guest", "user", "test"
    );

    private ReservedUsernames() {
    }

    public static boolean isReserved(String normalizedUsername) {
        return NAMES.contains(normalizedUsername);
    }
}
