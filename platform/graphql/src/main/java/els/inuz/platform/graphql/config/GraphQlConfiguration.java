package els.inuz.platform.graphql.config;

import graphql.analysis.MaxQueryComplexityInstrumentation;
import graphql.analysis.MaxQueryDepthInstrumentation;
import graphql.scalars.ExtendedScalars;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

@Configuration(proxyBeanMethods = false)
public class GraphQlConfiguration {
    @Bean
    RuntimeWiringConfigurer commonScalars() {
        return builder ->
                builder.scalar(ExtendedScalars.DateTime)
                        .scalar(ExtendedScalars.GraphQLBigDecimal)
                        .scalar(ExtendedScalars.GraphQLBigDecimal.transform(b -> b.name("Decimal")))
                        .scalar(ExtendedScalars.GraphQLLong);
    }

    @Bean
    MaxQueryDepthInstrumentation depthLimit(@Value("${inuz.graphql.max-depth}") int depth) {
        return new MaxQueryDepthInstrumentation(depth);
    }

    @Bean
    MaxQueryComplexityInstrumentation complexityLimit(
            @Value("${inuz.graphql.max-complexity}") int complexity) {
        return new MaxQueryComplexityInstrumentation(complexity);
    }
}
