package els.inuz.platform.core.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;

/**
 * Registers core adapters and mapped base types only under the core module root; selecting the
 * module does not scan every Inuz package.
 */
@AutoConfiguration
@ComponentScan("els.inuz.platform.core")
@EntityScan("els.inuz.platform.core")
public class CoreAutoConfiguration {}
