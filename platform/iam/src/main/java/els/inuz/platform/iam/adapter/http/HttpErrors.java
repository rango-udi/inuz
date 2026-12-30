package els.inuz.platform.iam.adapter.http;

import els.inuz.platform.core.contract.error.ErrorCode;
import els.inuz.platform.core.contract.error.ErrorMessages;

import jakarta.servlet.http.*;

import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.*;

@Component
public final class HttpErrors {
    private final ErrorMessages messages;
    private final JsonMapper json;

    public HttpErrors(ErrorMessages messages, JsonMapper json) {
        this.messages = messages;
        this.json = json;
    }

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
