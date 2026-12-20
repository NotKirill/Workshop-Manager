package notkirill.workshopmanager.security.auth;

import notkirill.workshopmanager.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthValidatorTest {
    private static final String STRONG_START = "Aa1!";

    private final AuthValidator validator = new AuthValidator();

    @Test
    void passwordOverSeventyTwoBytesIsWeak() {
        String password = STRONG_START + "a".repeat(69);

        assertThatThrownBy(() -> validator.validatePasswordSignUp(password))
                .isInstanceOfSatisfying(BadRequestException.class,
                                        e -> assertThat(e.getCode()).isEqualTo("WEAK_PASSWORD"));
    }

    @Test
    void nonLatinLettersCountByTheirBytes() {
        String password = STRONG_START + "ж".repeat(35);

        assertThatThrownBy(() -> validator.validatePasswordSignUp(password))
                .isInstanceOfSatisfying(BadRequestException.class,
                                        e -> assertThat(e.getCode()).isEqualTo("WEAK_PASSWORD"));
    }

    @Test
    void seventyTwoBytePasswordIsAcceptedAndHashable() {
        String password = STRONG_START + "a".repeat(68);

        assertThatCode(() -> validator.validatePasswordSignUp(password)).doesNotThrowAnyException();
        assertThatCode(() -> new BCryptPasswordEncoder(4).encode(password)).doesNotThrowAnyException();
    }
}
