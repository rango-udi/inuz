package els.inuz.platform.iam.adapter.http;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.CoreError;
import els.inuz.platform.core.contract.operation.OperationalGuard;
import els.inuz.platform.iam.contract.error.IamError;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.web.filter.OncePerRequestFilter;

import java.io.*;

/** Reads at most the configured byte limit before JSON parsing, including chunked requests. */
public final class RequestGuard extends OncePerRequestFilter {
    private final int maximum;
    private final RequestLimits limits;
    private final HttpErrors errors;
    private final OperationalGuard operational;

    public RequestGuard(
            int maximum, RequestLimits limits, HttpErrors errors, OperationalGuard operational) {
        this.maximum = maximum;
        this.limits = limits;
        this.errors = errors;
        this.operational = operational;
    }

    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String path = request.getRequestURI();
        if (!SetPaths.PROTECTED.contains(path)) {
            chain.doFilter(request, response);
            return;
        }
        try {
            operational.check();
        } catch (BusinessException failure) {
            errors.write(request, response, 503, failure.error());
            return;
        }
        if (!request.getMethod().equals("POST")) {
            errors.write(request, response, 405, CoreError.INVALID_DATA);
            return;
        }
        boolean auth = path.startsWith("/auth/");
        if (!limits.allow((auth ? "auth:" : "api:") + request.getRemoteAddr(), auth)) {
            response.setHeader("Retry-After", Long.toString(limits.retryAfter(auth)));
            errors.write(request, response, 429, IamError.RATE_LIMIT);
            return;
        }
        if (request.getContentType() == null
                || !request.getContentType()
                        .split(";", 2)[0]
                        .strip()
                        .equalsIgnoreCase("application/json")) {
            errors.write(request, response, 415, CoreError.INVALID_DATA);
            return;
        }
        byte[] body = request.getInputStream().readNBytes(maximum + 1);
        if (body.length > maximum) {
            errors.write(request, response, 413, () -> "INUZ-GRAPHQL-E0003");
            return;
        }
        var wrapped =
                new HttpServletRequestWrapper(request) {
                    public ServletInputStream getInputStream() {
                        var input = new ByteArrayInputStream(body);
                        return new ServletInputStream() {
                            public int read() {
                                return input.read();
                            }

                            public boolean isFinished() {
                                return input.available() == 0;
                            }

                            public boolean isReady() {
                                return true;
                            }

                            public void setReadListener(ReadListener listener) {
                                throw new UnsupportedOperationException(
                                        "Synchronous request body only");
                            }
                        };
                    }

                    public BufferedReader getReader() {
                        return new BufferedReader(
                                new InputStreamReader(
                                        getInputStream(), java.nio.charset.StandardCharsets.UTF_8));
                    }
                };
        response.setHeader("Cache-Control", "no-store");
        chain.doFilter(wrapped, response);
    }

    private static final class SetPaths {
        static final java.util.Set<String> PROTECTED =
                java.util.Set.of(
                        "/graphql",
                        "/auth/login",
                        "/auth/register",
                        "/auth/refresh",
                        "/auth/logout",
                        "/iam/members");
    }
}
