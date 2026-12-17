package notkirill.workshopmanager.security;

import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.userdetails.UserDetails;

public final class AccountStatus {
    private AccountStatus() {
    }

    public static boolean isActive(UserDetails user) {
        return !isApprovalPending(user) && user.isEnabled() && user.isAccountNonLocked();
    }

    public static void requireActive(UserDetails user) {
        if (isApprovalPending(user)) {
            throw new AccountPendingException();
        }
        if (!user.isEnabled()) {
            throw new DisabledException("Account is disabled");
        }
        if (!user.isAccountNonLocked()) {
            throw new LockedException("Account is locked");
        }
    }

    private static boolean isApprovalPending(UserDetails user) {
        return user instanceof UserPrincipal principal && principal.isApprovalPending();
    }
}
