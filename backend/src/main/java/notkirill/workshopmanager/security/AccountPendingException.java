package notkirill.workshopmanager.security;

import org.springframework.security.authentication.AccountStatusException;

public class AccountPendingException extends AccountStatusException {
    public AccountPendingException() {
        super("Account is waiting for approval");
    }
}
