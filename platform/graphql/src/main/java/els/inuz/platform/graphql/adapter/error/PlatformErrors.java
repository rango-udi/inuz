package els.inuz.platform.graphql.adapter.error;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.ErrorCode;
import els.inuz.platform.core.contract.error.ErrorMessages;

import graphql.*;
import graphql.schema.DataFetchingEnvironment;

import org.springframework.graphql.execution.*;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
final class PlatformErrors extends DataFetcherExceptionResolverAdapter {
    private final ErrorMessages messages;

    PlatformErrors(ErrorMessages messages) {
        this.messages = messages;
    }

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
