package els.inuz.platform.iam.adapter.http;

import els.inuz.platform.core.contract.error.ErrorCode;
import els.inuz.platform.core.contract.error.ErrorMessages;

import jakarta.servlet.http.*;

import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.*;

/**
 * Writes a safe localized HTTP error with a new trace ID and code-only operational logging.
 *
 * <p>Security filters and controller advice share this writer; it does not expose the original
 * exception, request body, credential values or database diagnostics. A response already committed
 * is left alone.
 */
@Component
public final class HttpErrors {
    /** The resolver for language-independent codes and localized message/action strings. */
    private final ErrorMessages messages;

    /** The configured JSON mapper used for the fixed error payload. */
    private final JsonMapper json;

    /**
     * Wires shared HTTP error formatting.
     *
     * @param messages the application message resolver
     * @param json the application JSON mapper
     */
    public HttpErrors(ErrorMessages messages, JsonMapper json) {
        this.messages = messages;
        this.json = json;
    }

    /**
     * Sets the supplied status, UTF-8 JSON and no-store policy, then returns code, message, action
     * and traceId.
     *
     * @param request the request whose locale chooses the display language
     * @param response the uncommitted response to write; committed responses are ignored
     * @param status the status selected by the caller, such as 401, 403, 429 or 503
     * @param error the registered condition to render
     * @throws IOException if the response writer cannot accept the payload
     */
    public void write(
            HttpServletRequest request, HttpServletResponse response, int status, ErrorCode error)
            throws IOException {
        if (response.isCommitted()) return;
        var text = messages.resolve(error, request.getLocale());
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        String trace = UUID.randomUUID().toString();
        var logger = org.slf4j.LoggerFactory.getLogger(HttpErrors.class);
        if (error.code().matches(".*-W[0-9]{4}"))
            logger.warn("{} traceId={} HTTP request was refused.", error.code(), trace);
        else logger.error("{} traceId={} HTTP request was refused.", error.code(), trace);
        response.getWriter()
                .write(
                        json.writeValueAsString(
                                Map.of(
                                        "code",
                                        text.code(),
                                        "message",
                                        text.message(),
                                        "action",
                                        text.action(),
                                        "traceId",
                                        trace)));
    }
}
