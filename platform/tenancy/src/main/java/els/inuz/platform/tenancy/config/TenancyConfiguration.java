package els.inuz.platform.tenancy.config;

import els.inuz.platform.tenancy.contract.context.TenantContext;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
class TenancyConfiguration {
    @Bean
    HibernatePropertiesCustomizer tenantResolver() {
        return properties ->
                properties.put(
                        "hibernate.tenant_identifier_resolver",
                        new CurrentTenantIdentifierResolver<String>() {
                            public String resolveCurrentTenantIdentifier() {
                                return TenantContext.current() == null
                                        ? "__unscoped__"
                                        : TenantContext.current();
                            }

                            public boolean validateExistingCurrentSessions() {
                                return true;
                            }
                        });
    }
}
