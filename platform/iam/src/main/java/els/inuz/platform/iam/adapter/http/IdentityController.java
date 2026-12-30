package els.inuz.platform.iam.adapter.http;

import els.inuz.platform.iam.application.IdentityService;
import els.inuz.platform.iam.contract.identity.CurrentUserProvider;

import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
class IdentityController {
    private final IdentityService identity;
    private final CurrentUserProvider current;
    private final RequestLimits limits;

    IdentityController(
            IdentityService identity, CurrentUserProvider current, RequestLimits limits) {
        this.identity = identity;
        this.current = current;
        this.limits = limits;
    }

    record Registration(String username, String password) {}

    record Login(String username, String password, String tenantId) {}

    record Refresh(String refreshToken) {}

    record Member(UUID userId, String role) {}

    @PostMapping("/auth/register")
    Map<String, UUID> register(@RequestBody Registration request) {
        return Map.of("id", identity.register(request.username(), request.password()));
    }

    @PostMapping("/auth/login")
    IdentityService.Tokens login(@RequestBody Login request) {
        if (request.username() != null && request.username().length() > 128)
            throw new els.inuz.platform.core.contract.error.BusinessException(
                    els.inuz.platform.core.contract.error.CoreError.INVALID_DATA);
        if (request.username() != null
                && !limits.allow("account:" + request.username().toLowerCase(Locale.ROOT), true))
            throw new els.inuz.platform.core.contract.error.BusinessException(
                    els.inuz.platform.iam.contract.error.IamError.RATE_LIMIT);
        return identity.login(request.username(), request.password(), request.tenantId());
    }

    @PostMapping("/auth/refresh")
    IdentityService.Tokens refresh(@RequestBody Refresh request) {
        return identity.refresh(request.refreshToken());
    }

    @PostMapping("/auth/logout")
    Map<String, Boolean> logout(@RequestBody Refresh request) {
        identity.logout(request.refreshToken());
        return Map.of("revoked", true);
    }

    @PostMapping("/iam/members")
    Map<String, Boolean> member(@RequestBody Member request) {
        identity.grant(current.required(), request.userId(), request.role());
        return Map.of("updated", true);
    }
}
