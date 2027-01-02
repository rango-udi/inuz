package els.inuz.platform.notification.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;

/**
 * Registers the inbox, authenticated API and JDBC persistence without creating a delivery channel.
 */
@AutoConfiguration
@ComponentScan("els.inuz.platform.notification")
public class NotificationAutoConfiguration {}
