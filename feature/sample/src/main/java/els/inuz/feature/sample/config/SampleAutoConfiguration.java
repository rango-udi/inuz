package els.inuz.feature.sample.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;

/**
 * Registers the selected sample feature's adapters, services and JPA entity scope; it does not
 * enable unrelated features.
 */
@AutoConfiguration
@ComponentScan("els.inuz.feature.sample")
@EntityScan("els.inuz.feature.sample")
public class SampleAutoConfiguration {}
