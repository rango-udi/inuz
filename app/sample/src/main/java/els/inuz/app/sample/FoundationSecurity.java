package els.inuz.app.sample;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.*;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Adds the process-identity response header used to bind CLI readiness to the owned JVM.
 *
 * <p>This nonce distinguishes processes; it is not a substitute for user authentication or
 * authorization.
 */
@Configuration(proxyBeanMethods = false)
public class FoundationSecurity {
    /**
     * Registers the API response-header filter; the health contributor supplies the header for a
     * separate management context too.
     */
    @Bean
    OncePerRequestFilter instanceIdentity() {
        return new OncePerRequestFilter() {
            /**
             * Adds the configured instance nonce, or unmanaged for a direct launch, before
             * continuing the servlet chain.
             */
            @Override
            protected void doFilterInternal(
                    HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                    throws IOException, ServletException {
                response.setHeader(
                        "X-Inuz-Instance", System.getProperty("inuz.instanceId", "unmanaged"));
                chain.doFilter(request, response);
            }
        };
    }
}
