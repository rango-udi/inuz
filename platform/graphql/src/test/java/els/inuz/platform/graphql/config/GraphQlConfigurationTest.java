package els.inuz.platform.graphql.config;

import static org.junit.jupiter.api.Assertions.*;

import graphql.GraphQL;
import graphql.schema.idl.*;

import org.junit.jupiter.api.Test;

class GraphQlConfigurationTest {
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

    @Test
    void allowedQueryExecutesWithConfiguredScalars() {
        var result = graph(10, 200).execute("{ child { value } }");
        assertTrue(result.getErrors().isEmpty());
        assertEquals(
                java.util.Map.of("child", java.util.Map.of("value", "ready")), result.getData());
    }

    @Test
    void excessiveDepthIsRejected() {
        assertFalse(graph(1, 200).execute("{ child { value } }").getErrors().isEmpty());
    }

    @Test
    void excessiveComplexityIsRejected() {
        assertFalse(graph(10, 1).execute("{ child { value } }").getErrors().isEmpty());
    }
}
