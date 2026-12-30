package els.inuz.platform.iam.application;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.iam.contract.error.IamError;

import org.passay.*;
import org.passay.rule.LengthRule;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.*;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@Component
public final class PasswordPolicy {
    private final IdentityOptions options;
    private final PasswordEncoder encoder;
    private final String dummy;

    public PasswordPolicy(IdentityOptions options) {
        this.options = options;
        encoder =
                new DelegatingPasswordEncoder(
                        "bcrypt",
                        Map.of("bcrypt", new BCryptPasswordEncoder(options.bcryptStrength())));
        dummy = encoder.encode(java.util.UUID.randomUUID().toString());
    }

    public String encode(String password) {
        if (password == null
                || password.getBytes(StandardCharsets.UTF_8).length > 72
                || !new DefaultPasswordValidator(
                                new LengthRule(options.passwordMin(), options.passwordMax()))
                        .validate(new PasswordData(password))
                        .isValid()) throw new BusinessException(IamError.PASSWORD);
        return encoder.encode(password);
    }

    public boolean matches(String password, String encoded) {
        if (password == null || password.getBytes(StandardCharsets.UTF_8).length > 72) return false;
        return encoder.matches(password, encoded == null ? dummy : encoded) && encoded != null;
    }
}
