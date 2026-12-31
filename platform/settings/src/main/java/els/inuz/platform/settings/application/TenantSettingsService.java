package els.inuz.platform.settings.application;

import els.inuz.platform.core.contract.audit.AuditTrail;
import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.iam.contract.identity.CurrentUserProvider;
import els.inuz.platform.settings.application.port.outbound.SettingRepository;
import els.inuz.platform.settings.contract.definition.*;
import els.inuz.platform.settings.contract.error.SettingsError;
import els.inuz.platform.settings.contract.value.*;
import els.inuz.platform.tenancy.contract.context.TenantContext;
import els.inuz.platform.tenancy.contract.transaction.TenantTransactions;

import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Tenant-setting use cases: authenticated administration and trusted in-process effective reads.
 * Writes use compare-and-set versions and append audit metadata in the same transaction.
 * Definitions are registered by code, while values are read fresh for every operation.
 */
@Service
public final class TenantSettingsService implements TenantSettings {
    /** Immutable key/type/default registrations from the selected modules. */
    private final SettingRegistry registry;

    /** Persistence port sharing the scoped transaction connection. */
    private final SettingRepository repository;

    /** Server-verified administrator identity; no tenant ID is accepted from API input. */
    private final CurrentUserProvider users;

    /** Shared Hibernate/JDBC transaction boundary with PostgreSQL RLS scope. */
    private final TenantTransactions transactions;

    /** Transaction-bound audit writer; values and defaults are never included. */
    private final AuditTrail audit;

    /**
     * Receives application services without reading values or opening a transaction.
     *
     * @param registry selected definitions
     * @param repository tenant persistence
     * @param users verified actor source
     * @param transactions scoped database boundary
     * @param audit atomic audit writer
     */
    public TenantSettingsService(
            SettingRegistry registry,
            SettingRepository repository,
            CurrentUserProvider users,
            TenantTransactions transactions,
            AuditTrail audit) {
        this.registry = registry;
        this.repository = repository;
        this.users = users;
        this.transactions = transactions;
        this.audit = audit;
    }

    /**
     * Lists the bounded registered keys, never exposing orphan rows for removed modules.
     *
     * @return sorted effective views for the current actor's tenant
     * @throws BusinessException if settings:read is absent
     */
    public List<SettingValue> list() {
        var user = users.required();
        user.require("settings:read");
        return transactions.read(
                user.tenantId(),
                () -> {
                    Map<String, SettingRepository.Stored> stored = new HashMap<>();
                    repository.all().forEach(row -> stored.put(row.key(), row));
                    return registry.all().stream()
                            .map(def -> view(def, stored.get(def.key())))
                            .toList();
                });
    }

    /**
     * Reads a public administrative view without allowing the client to select another tenant.
     *
     * @param key registered literal key
     * @return effective value, default and compare-and-set version
     */
    public SettingValue setting(String key) {
        var user = users.required();
        user.require("settings:read");
        var definition = registry.required(key);
        return transactions.read(user.tenantId(), () -> view(definition, repository.find(key)));
    }

    /**
     * Replaces one non-secret override, retaining the default in the definition.
     *
     * @param key registered key
     * @param value canonical text for its registered type
     * @param version last view version; 0 means no row has ever been written
     * @return the saved effective view with incremented version
     * @throws BusinessException on permission, key, value or version failure
     */
    public SettingValue set(String key, String value, long version) {
        return change(key, value, version, false);
    }

    /**
     * Clears the override while retaining an increasing stored version; no row is deleted.
     *
     * @param key registered key
     * @param version last view version, including prior resets
     * @return the default-backed view at the new version
     * @throws BusinessException on permission, key or version failure
     */
    public SettingValue reset(String key, long version) {
        return change(key, null, version, true);
    }

    /**
     * Checks authorization before validation, then saves and audits atomically without logging
     * values.
     */
    private SettingValue change(String key, String value, long version, boolean reset) {
        var user = users.required();
        user.require("settings:write");
        var definition = registry.required(key);
        if (version < 0 || version == Long.MAX_VALUE)
            throw new BusinessException(SettingsError.INVALID_VALUE);
        String checked = reset ? null : definition.type().validate(value);
        return transactions.write(
                user.tenantId(),
                () -> {
                    var saved = repository.save(key, checked, version);
                    if (saved == null) throw new BusinessException(SettingsError.CONCURRENT_UPDATE);
                    audit.append(
                            UUID.randomUUID(),
                            user.tenantId(),
                            user.id(),
                            reset ? "settings.value.reset" : "settings.value.changed",
                            saved.id());
                    return view(definition, saved);
                });
    }

    /** {@inheritDoc} */
    public String value(String key) {
        var definition = registry.required(key);
        String tenant = TenantContext.required();
        return transactions.read(tenant, () -> view(definition, repository.find(key)).value());
    }

    /** {@inheritDoc} */
    public boolean enabled(String key) {
        if (registry.required(key).type() != SettingType.BOOLEAN)
            throw new BusinessException(SettingsError.INVALID_VALUE);
        return Boolean.parseBoolean(value(key));
    }

    /** {@inheritDoc} */
    public void requireEnabled(String key) {
        if (!enabled(key)) throw new BusinessException(SettingsError.FEATURE_DISABLED);
    }

    /** Resolves reset/default semantics and validates persisted values before applying them. */
    private SettingValue view(SettingDefinition definition, SettingRepository.Stored stored) {
        boolean overridden = stored != null && stored.value() != null;
        String value =
                overridden ? definition.type().validate(stored.value()) : definition.defaultValue();
        return new SettingValue(
                definition.key(),
                definition.type(),
                value,
                definition.defaultValue(),
                stored == null ? 0 : stored.version(),
                overridden);
    }
}
