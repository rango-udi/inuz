package els.inuz.platform.graphql.config;

import graphql.analysis.MaxQueryComplexityInstrumentation;
import graphql.analysis.MaxQueryDepthInstrumentation;
import graphql.scalars.ExtendedScalars;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

/**
 * Registers the shared scalar implementations and independent depth/complexity guards.
 *
 * <p>Applications compose their Query/Mutation roots with module schemas. Decimal and BigDecimal
 * both use the exact-decimal scalar, while DateTime expects an offset-aware value and Long carries
 * version counters. Complexity estimation does not replace explicit page and byte limits.
 */
@Configuration(proxyBeanMethods = false)
public class GraphQlConfiguration {
    /**
     * Supplies the wiring callback for DateTime, BigDecimal, Decimal and Long.
     *
     * @return the shared scalar-wiring configurer
     */
    @Bean
    RuntimeWiringConfigurer commonScalars() {
        return builder ->
                builder.scalar(ExtendedScalars.DateTime)
                        .scalar(ExtendedScalars.GraphQLBigDecimal)
                        .scalar(ExtendedScalars.GraphQLBigDecimal.transform(b -> b.name("Decimal")))
                        .scalar(ExtendedScalars.GraphQLLong);
    }

    /**
     * Creates graphql-java's maximum selected-field depth instrumentation.
     *
     * @param depth the positive maximum depth from validated settings
     * @return the depth guard
     */
    @Bean
    MaxQueryDepthInstrumentation depthLimit(@Value("${inuz.graphql.max-depth}") int depth) {
        return new MaxQueryDepthInstrumentation(depth);
    }

    /**
     * Creates graphql-java's estimated query-complexity instrumentation.
     *
     * @param complexity the positive configured maximum estimate
     * @return the complexity guard
     */
    @Bean
    MaxQueryComplexityInstrumentation complexityLimit(
            @Value("${inuz.graphql.max-complexity}") int complexity) {
        return new MaxQueryComplexityInstrumentation(complexity);
    }
}
