package els.inuz.platform.tenancy.config;

import els.inuz.platform.tenancy.contract.context.TenantContext;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.*;

/**
 * Connects trusted TenantContext selection to Hibernate's current-tenant resolver.
 *
 * <p>The reserved unscoped sentinel is for contexts without business scope, not a tenant that API
 * callers may select. Transaction entry checks reject an already-open session for another tenant.
 */
@Configuration(proxyBeanMethods = false)
class TenancyConfiguration {
    /**
     * Adds the resolver through Hibernate properties and requires validation of current sessions
     * when the scope changes.
     */
    @Bean
    HibernatePropertiesCustomizer tenantResolver() {
        return properties ->
                properties.put(
                        "hibernate.tenant_identifier_resolver",
                        new CurrentTenantIdentifierResolver<String>() {
                            /**
                             * Returns the current trusted tenant, or the reserved __unscoped__
                             * sentinel when no scope exists.
                             *
                             * @return the selected tenant or the reserved unscoped identifier
                             */
                            public String resolveCurrentTenantIdentifier() {
                                return TenantContext.current() == null
                                        ? "__unscoped__"
                                        : TenantContext.current();
                            }

                            /**
                             * Requires Hibernate to validate that an existing session still belongs
                             * to the current selected tenant.
                             *
                             * @return true to reject reuse of a session for a different tenant
                             */
                            public boolean validateExistingCurrentSessions() {
                                return true;
                            }
                        });
    }
}
