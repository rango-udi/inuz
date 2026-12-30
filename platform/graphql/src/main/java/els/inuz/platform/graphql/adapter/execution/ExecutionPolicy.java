package els.inuz.platform.graphql.adapter.execution;

import els.inuz.platform.core.contract.error.ErrorMessages;

import graphql.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.server.*;
import org.springframework.graphql.support.DefaultExecutionGraphQlResponse;
import org.springframework.stereotype.Component;

import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeoutException;

/**
 * GraphQL execution deadline and normalization of uncoded syntax, coercion and limit errors.
 *
 * <p>After bearer authentication, a query with an unknown field produces a stable GraphQL
 * validation code rather than library/parser text. Existing coded business errors are retained. An
 * HTTP timeout or cancelled wait is not evidence that every write rolled back; tenant transactions
 * also apply a PostgreSQL statement deadline and clients must inspect uncertain write results
 * before retrying.
 */
@Component
final class ExecutionPolicy implements WebGraphQlInterceptor {
    /** The reactive response deadline derived from configured seconds. */
    private final Duration timeout;

    /** Localized messages/actions used to replace unclassified library error text. */
    private final ErrorMessages messages;

    /** Binds the positive execution deadline and shared message resolver. */
    ExecutionPolicy(
            @Value("${inuz.graphql.timeout-seconds}") long seconds, ErrorMessages messages) {
        this.timeout = Duration.ofSeconds(seconds);
        this.messages = messages;
    }

    /**
     * Applies the reactive deadline, creates a safe timeout response and normalizes only errors
     * that have no existing code.
     *
     * @param request the authenticated GraphQL request with its locale
     * @param chain the remaining reactive interceptor chain
     * @return the response publisher with deadline and error normalization applied
     */
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        return chain.next(request)
                .timeout(timeout)
                .onErrorResume(
                        TimeoutException.class,
                        ex -> {
                            var result =
                                    ExecutionResultImpl.newExecutionResult()
                                            .data(null)
                                            .addError(
                                                    error(
                                                            "INUZ-GRAPHQL-E0004",
                                                            request.getLocale(),
                                                            null))
                                            .build();
                            return Mono.just(
                                    new WebGraphQlResponse(
                                            new DefaultExecutionGraphQlResponse(
                                                    request.toExecutionInput(), result)));
                        })
                .map(
                        response ->
                                response.transform(
                                        builder ->
                                                builder.errors(
                                                        response
                                                                .getExecutionResult()
                                                                .getErrors()
                                                                .stream()
                                                                .map(
                                                                        original -> {
                                                                            if (original
                                                                                                    .getExtensions()
                                                                                            != null
                                                                                    && original.getExtensions()
                                                                                            .containsKey(
                                                                                                    "code"))
                                                                                return original;
                                                                            String code =
                                                                                    original
                                                                                                            .getErrorType()
                                                                                                    == graphql
                                                                                                            .ErrorType
                                                                                                            .ExecutionAborted
                                                                                            ? "INUZ-GRAPHQL-E0003"
                                                                                            : original
                                                                                                                    instanceof
                                                                                                                    graphql
                                                                                                                            .schema
                                                                                                                            .CoercingParseValueException
                                                                                                            || original
                                                                                                                    instanceof
                                                                                                                    graphql
                                                                                                                            .execution
                                                                                                                            .NonNullableValueCoercedAsNullException
                                                                                                    ? "INUZ-GRAPHQL-E0002"
                                                                                                    : original
                                                                                                                                    .getErrorType()
                                                                                                                            == graphql
                                                                                                                                    .ErrorType
                                                                                                                                    .InvalidSyntax
                                                                                                                    || original
                                                                                                                                    .getErrorType()
                                                                                                                            == graphql
                                                                                                                                    .ErrorType
                                                                                                                                    .ValidationError
                                                                                                            ? "INUZ-GRAPHQL-E0001"
                                                                                                            : "INUZ-GRAPHQL-E9999";
                                                                            return error(
                                                                                    code,
                                                                                    request
                                                                                            .getLocale(),
                                                                                    original);
                                                                        })
                                                                .toList())));
    }

    /**
     * Creates a fresh trace ID, resolves safe text and retains original locations/path without
     * copying the original error message.
     */
    private GraphQLError error(String code, Locale locale, GraphQLError original) {
        var text = messages.resolve(() -> code, locale);
        var builder =
                GraphqlErrorBuilder.newError()
                        .message(text.message())
                        .errorType(org.springframework.graphql.execution.ErrorType.BAD_REQUEST)
                        .extensions(
                                Map.of(
                                        "code",
                                        code,
                                        "action",
                                        text.action(),
                                        "traceId",
                                        UUID.randomUUID().toString()));
        if (original != null) {
            if (original.getLocations() != null) builder.locations(original.getLocations());
            if (original.getPath() != null) builder.path(original.getPath());
        }
        return builder.build();
    }
}
