package els.inuz.platform.graphql.config;

import static org.junit.jupiter.api.Assertions.*;

import graphql.GraphQL;
import graphql.schema.idl.*;

import org.junit.jupiter.api.Test;

/** Runs an in-memory GraphQL schema with the configured scalar/depth/complexity guards. */
class GraphQlConfigurationTest {
    /**
     * Builds a tiny deterministic schema with the requested limits so allowed and rejected queries
     * use the same wiring.
     */
    private GraphQL graph(int depth, int complexity) {
        GraphQlConfiguration config = new GraphQlConfiguration();
        var types =
                new SchemaParser()
                        .parse(
                                "scalar DateTime\n"
                                        + "scalar BigDecimal\n"
                                        + "type Query { child: Child! }\n"
                                        + "type Child { value: String! }");
        var wiring = RuntimeWiring.newRuntimeWiring();
        config.commonScalars().configure(wiring);
        wiring.type(
                "Query",
                type ->
                        type.dataFetcher(
                                "child", environment -> java.util.Map.of("value", "ready")));
        var schema = new SchemaGenerator().makeExecutableSchema(types, wiring.build());
        return GraphQL.newGraphQL(schema)
                .instrumentation(
                        new graphql.execution.instrumentation.ChainedInstrumentation(
                                java.util.List.of(
                                        config.depthLimit(depth),
                                        config.complexityLimit(complexity))))
                .build();
    }

    /** Executes a permitted query and verifies the configured shared scalar behavior. */
    @Test
    void allowedQueryExecutesWithConfiguredScalars() {
        var result = graph(10, 200).execute("{ child { value } }");
        assertTrue(result.getErrors().isEmpty());
        assertEquals(
                java.util.Map.of("child", java.util.Map.of("value", "ready")), result.getData());
    }

    /**
     * Requires the depth instrumentation to reject a nested selection above the configured maximum.
     */
    @Test
    void excessiveDepthIsRejected() {
        assertFalse(graph(1, 200).execute("{ child { value } }").getErrors().isEmpty());
    }

    /**
     * Requires the complexity instrumentation to reject a selection above the configured estimate.
     */
    @Test
    void excessiveComplexityIsRejected() {
        assertFalse(graph(10, 1).execute("{ child { value } }").getErrors().isEmpty());
    }
}
