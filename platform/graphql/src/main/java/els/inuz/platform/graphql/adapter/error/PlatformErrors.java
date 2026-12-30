package els.inuz.platform.graphql.adapter.error;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.ErrorCode;
import els.inuz.platform.core.contract.error.ErrorMessages;

import graphql.*;
import graphql.schema.DataFetchingEnvironment;

import org.springframework.graphql.execution.*;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * GraphQL exception adapter returning safe localized codes/actions and trace IDs.
 *
 * <p>Direct business failures retain their registered code; recognized query-timeout causes receive
 * the deadline code. Other failures receive the generic GraphQL code. The logger records code,
 * trace and exception simple name, not the raw exception stack or SQL message.
 */
@Component
final class PlatformErrors extends DataFetcherExceptionResolverAdapter {
    /** The shared code-to-localized-text resolver. */
    private final ErrorMessages messages;

    /** Receives the application's module message resolver. */
    PlatformErrors(ErrorMessages messages) {
        this.messages = messages;
    }

    /**
     * Maps the failure into one error with the field path/location from the fetching environment;
     * BAD_REQUEST classification is GraphQL metadata, not a promise about HTTP status.
     */
    @Override
    protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
        ErrorCode code =
                ex instanceof BusinessException business
                        ? business.error()
                        : () -> "INUZ-GRAPHQL-E9999";
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof org.springframework.dao.QueryTimeoutException
                    || cause instanceof jakarta.persistence.QueryTimeoutException) {
                code = () -> "INUZ-GRAPHQL-E0004";
                break;
            }
        }
        var text = messages.resolve(code, env.getLocale());
        String trace = UUID.randomUUID().toString();
        org.slf4j.LoggerFactory.getLogger(PlatformErrors.class)
                .error(
                        "{} traceId={} exception={}",
                        code.code(),
                        trace,
                        ex.getClass().getSimpleName());
        return GraphqlErrorBuilder.newError(env)
                .message(text.message())
                .errorType(org.springframework.graphql.execution.ErrorType.BAD_REQUEST)
                .extensions(Map.of("code", text.code(), "action", text.action(), "traceId", trace))
                .build();
    }
}
