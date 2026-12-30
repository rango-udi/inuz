package els.inuz.app.sample;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.*;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Adds the process identity header used by the native lifecycle readiness check. */
@Configuration(proxyBeanMethods = false)
public class FoundationSecurity {
    @Bean
    OncePerRequestFilter instanceIdentity() {
        return new OncePerRequestFilter() {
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
