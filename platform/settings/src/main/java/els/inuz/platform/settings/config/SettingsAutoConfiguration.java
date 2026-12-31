package els.inuz.platform.settings.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/** Registers tenant-setting definitions, application services and JDBC/GraphQL adapters. */
@AutoConfiguration
@ComponentScan("els.inuz.platform.settings")
public class SettingsAutoConfiguration {}
