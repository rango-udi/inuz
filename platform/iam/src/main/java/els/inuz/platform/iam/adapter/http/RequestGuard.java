package els.inuz.platform.iam.adapter.http;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.CoreError;
import els.inuz.platform.core.contract.operation.OperationalGuard;
import els.inuz.platform.iam.contract.error.IamError;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.web.filter.OncePerRequestFilter;

import java.io.*;

/**
 * Pre-authentication HTTP guard for the identity and GraphQL entry points.
 *
 * <p>It verifies operational dependencies, method, IP bucket, JSON media type and encoded byte
 * limit before JSON parsing. The body is bounded to maximum + 1 bytes, including chunked requests.
 * Other paths proceed to the security chain and are not implicitly authorized by this filter.
 */
public final class RequestGuard extends OncePerRequestFilter {
    /**
     * The validated positive encoded-body byte cap; it leaves integer space for one look-ahead
     * byte.
     */
    private final int maximum;

    /** The shared process-local login/API bucket collection. */
    private final RequestLimits limits;

    /** The safe error writer used before controller invocation. */
    private final HttpErrors errors;

    /** The application gate for required logging and database protections. */
    private final OperationalGuard operational;

    /**
     * Binds the byte cap and shared request gates without reading a request.
     *
     * @param maximum the maximum JSON request bytes, at most Integer.MAX_VALUE - 1
     * @param limits the process-local request limiter
     * @param errors the localized HTTP failure formatter
     * @param operational the application operational check
     */
    public RequestGuard(
            int maximum, RequestLimits limits, HttpErrors errors, OperationalGuard operational) {
        this.maximum = maximum;
        this.limits = limits;
        this.errors = errors;
        this.operational = operational;
    }

    /**
     * Checks only the listed protected paths, buffers an accepted body for synchronous parsing and
     * passes it to the next filter. Dependency, method, rate, type and byte-limit failures are
     * written before the chain runs.
     */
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
                    /**
                     * Returns a fresh synchronous stream over the already bounded byte array, so
                     * downstream parsing cannot read beyond the accepted body.
                     *
                     * @return a new stream positioned at the start of the accepted body
                     */
                    public ServletInputStream getInputStream() {
                        var input = new ByteArrayInputStream(body);
                        return new ServletInputStream() {
                            /**
                             * Reads the next buffered byte or -1 at the end; no network read
                             * occurs.
                             *
                             * @return the next unsigned byte, or -1 when exhausted
                             */
                            public int read() {
                                return input.read();
                            }

                            /**
                             * Reports whether the buffered input has no bytes left.
                             *
                             * @return true when all buffered bytes have been consumed
                             */
                            public boolean isFinished() {
                                return input.available() == 0;
                            }

                            /**
                             * Reports readiness for synchronous in-memory consumption.
                             *
                             * @return true because reading the buffer does not block
                             */
                            public boolean isReady() {
                                return true;
                            }

                            /**
                             * Rejects asynchronous read callbacks because this wrapper implements
                             * synchronous body replay only.
                             *
                             * @param listener the unsupported asynchronous callback
                             * @throws UnsupportedOperationException for every attempted
                             *     registration
                             */
                            public void setReadListener(ReadListener listener) {
                                throw new UnsupportedOperationException(
                                        "Synchronous request body only");
                            }
                        };
                    }

                    /**
                     * Decodes the bounded request bytes as UTF-8 rather than reopening the network
                     * input.
                     *
                     * @return a new UTF-8 reader positioned at the start of the accepted body
                     */
                    public BufferedReader getReader() {
                        return new BufferedReader(
                                new InputStreamReader(
                                        getInputStream(), java.nio.charset.StandardCharsets.UTF_8));
                    }
                };
        response.setHeader("Cache-Control", "no-store");
        chain.doFilter(wrapped, response);
    }

    /** The exact HTTP paths that require the pre-authentication body and operational checks. */
    private static final class SetPaths {
        /**
         * Identity POST endpoints and /graphql; authorization of all paths remains the security
         * chain's responsibility.
         */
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
