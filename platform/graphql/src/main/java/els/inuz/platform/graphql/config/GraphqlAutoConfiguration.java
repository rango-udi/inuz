package els.inuz.platform.graphql.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;

@AutoConfiguration
@ComponentScan("els.inuz.platform.graphql")
@EntityScan("els.inuz.platform.graphql")
public class GraphqlAutoConfiguration {}
