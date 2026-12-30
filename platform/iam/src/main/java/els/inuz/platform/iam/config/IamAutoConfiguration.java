package els.inuz.platform.iam.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;

/**
 * Registers identity services, security adapters and module entity scope without making internal
 * packages public module contracts.
 */
@AutoConfiguration
@ComponentScan("els.inuz.platform.iam")
@EntityScan("els.inuz.platform.iam")
public class IamAutoConfiguration {}
