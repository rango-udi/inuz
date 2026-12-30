package els.inuz.platform.iam.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;

@AutoConfiguration
@ComponentScan("els.inuz.platform.iam")
@EntityScan("els.inuz.platform.iam")
public class IamAutoConfiguration {}
