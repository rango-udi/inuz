package els.inuz.platform.iam.adapter.http;

import els.inuz.platform.iam.application.IdentityService;
import els.inuz.platform.iam.contract.identity.CurrentUserProvider;

import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * JSON-only endpoints delegating identity operations to the application service.
 *
 * <p>Login is POST /auth/login with username, password and tenantId; the guarded request body
 * supplies those values. Public registration is separately controlled by settings and never assigns
 * a role. Never log these DTOs: generated record toString methods include secret fields.
 */
@RestController
class IdentityController {
    /** The identity transaction/use-case service. */
    private final IdentityService identity;

    /** The server-established actor used for membership administration. */
    private final CurrentUserProvider current;

    /** The process-local account-name request limiter, in addition to the IP filter. */
    private final RequestLimits limits;

    /** Wires identity use cases, the authenticated actor provider and request limits. */
    IdentityController(
            IdentityService identity, CurrentUserProvider current, RequestLimits limits) {
        this.identity = identity;
        this.current = current;
        this.limits = limits;
    }

    /**
     * Public account-registration body; never log the DTO or its generated toString value.
     *
     * @param username the new account name, normalized by the service
     * @param password the new plaintext password from the protected request body
     */
    record Registration(String username, String password) {}

    /**
     * Login credentials and requested tenant; the tenant still requires active membership.
     *
     * @param username the account name to normalize
     * @param password the submitted plaintext secret; never log the record
     * @param tenantId the organization to select after password verification
     */
    record Login(String username, String password, String tenantId) {}

    /**
     * Single-use refresh or logout credential; never log this record.
     *
     * @param refreshToken the opaque raw refresh token, not its storage hash
     */
    record Refresh(String refreshToken) {}

    /**
     * Owner-authorized membership request; tenant comes from the authenticated principal.
     *
     * @param userId the active target account
     * @param role exactly owner or viewer
     */
    record Member(UUID userId, String role) {}

    /**
     * Handles account-only registration and returns the new ID; the service rejects disabled
     * registration and never grants membership.
     */
    @PostMapping("/auth/register")
    Map<String, UUID> register(@RequestBody Registration request) {
        return Map.of("id", identity.register(request.username(), request.password()));
    }

    /**
     * Bounds and normalizes the username for its request bucket, then delegates password and
     * membership verification.
     */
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

    /**
     * Consumes the request's opaque token once and returns replacement credentials; callers must
     * store the replacement.
     */
    @PostMapping("/auth/refresh")
    IdentityService.Tokens refresh(@RequestBody Refresh request) {
        return identity.refresh(request.refreshToken());
    }

    /**
     * Requests family revocation and always returns a non-disclosing revoked response for unknown
     * tokens.
     */
    @PostMapping("/auth/logout")
    Map<String, Boolean> logout(@RequestBody Refresh request) {
        identity.logout(request.refreshToken());
        return Map.of("revoked", true);
    }

    /**
     * Assigns a role only in the authenticated actor's tenant; the payload cannot select an
     * administration tenant.
     */
    @PostMapping("/iam/members")
    Map<String, Boolean> member(@RequestBody Member request) {
        identity.grant(current.required(), request.userId(), request.role());
        return Map.of("updated", true);
    }
}
