package els.inuz.platform.tenancy.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;

/**
 * Registers tenant context/transaction integration and mapped tenant base types from the selected
 * module.
 */
@AutoConfiguration
@ComponentScan("els.inuz.platform.tenancy")
@EntityScan("els.inuz.platform.tenancy")
public class TenancyAutoConfiguration {}
