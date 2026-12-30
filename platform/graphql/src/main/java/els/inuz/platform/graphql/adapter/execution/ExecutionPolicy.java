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

@Component
final class ExecutionPolicy implements WebGraphQlInterceptor {
    private final Duration timeout;
    private final ErrorMessages messages;

    ExecutionPolicy(
            @Value("${inuz.graphql.timeout-seconds}") long seconds, ErrorMessages messages) {
        this.timeout = Duration.ofSeconds(seconds);
        this.messages = messages;
    }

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
