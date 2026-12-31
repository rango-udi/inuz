package els.inuz.platform.settings.adapter.graphql;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.ErrorMessages;
import els.inuz.platform.settings.application.TenantSettingsService;
import els.inuz.platform.settings.contract.value.SettingValue;

import org.springframework.graphql.data.method.annotation.*;
import org.springframework.stereotype.Controller;

import java.util.*;
import java.util.function.Supplier;

/**
 * GraphQL tenant-setting administration. With an authenticated owner token, query {@code {
 * tenantSetting(key: "sample.entries.create-enabled") { value version overridden } }} before a
 * mutation. Tenant identity comes exclusively from the verified caller, never input.
 */
@Controller
final class SettingsGraphQlController {
    /** Authorization, validation and transaction boundary. */
    private final TenantSettingsService service;

    /** Localized stable business-error message/action resolver. */
    private final ErrorMessages messages;

    /** Receives the application use cases and message resolver supplied by Spring. */
    SettingsGraphQlController(TenantSettingsService service, ErrorMessages messages) {
        this.service = service;
        this.messages = messages;
    }

    /**
     * Canonical override input; all fields are required by GraphQL.
     *
     * @param key the code-registered key
     * @param value literal canonical text, never interpolated
     * @param version the version returned by the last read
     */
    record Change(String key, String value, long version) {}

    /**
     * Reset input; the retained row version prevents stale version-0 writers after reset.
     *
     * @param key registered key
     * @param version last read version
     */
    record Reset(String key, long version) {}

    /**
     * Mutation response with either a value or recognized business errors.
     *
     * @param setting the saved view or null when rejected
     * @param userErrors localized errors, empty on success
     */
    record Payload(SettingValue setting, List<ErrorMessages.Text> userErrors) {}

    /**
     * Returns all registered keys for a caller with settings:read; catalog size is bounded at
     * startup.
     */
    @QueryMapping
    List<SettingValue> tenantSettings() {
        return service.list();
    }

    /** Resolves one registered setting in the authenticated tenant; unknown keys are rejected. */
    @QueryMapping
    SettingValue tenantSetting(@Argument String key) {
        return service.setting(key);
    }

    /**
     * Applies a version-checked override and reports a safe localized business failure when
     * rejected.
     */
    @MutationMapping
    Payload setTenantSetting(@Argument Change input, Locale locale) {
        return result(() -> service.set(input.key(), input.value(), input.version()), locale);
    }

    /**
     * Resets to the code-owned default and retains an incremented version for subsequent writes.
     */
    @MutationMapping
    Payload resetTenantSetting(@Argument Reset input, Locale locale) {
        return result(() -> service.reset(input.key(), input.version()), locale);
    }

    /**
     * Maps only declared business failures; unexpected exceptions continue to the GraphQL resolver.
     */
    private Payload result(Supplier<SettingValue> action, Locale locale) {
        try {
            return new Payload(action.get(), List.of());
        } catch (BusinessException ex) {
            return new Payload(null, List.of(messages.resolve(ex.error(), locale)));
        }
    }
}
