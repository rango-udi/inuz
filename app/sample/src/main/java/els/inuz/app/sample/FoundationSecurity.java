package els.inuz.app.sample;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Application APIs remain closed until token issuance, authorization and tenancy are implemented.
 */
@Configuration(proxyBeanMethods = false)
public class FoundationSecurity {
    @Bean
    SecurityFilterChain foundationChain(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(
                        auth ->
                                auth.requestMatchers(
                                                org.springframework.http.HttpMethod.GET,
                                                "/actuator/health",
                                                "/actuator/health/readiness",
                                                "/actuator/health/liveness")
                                        .permitAll()
                                        .anyRequest()
                                        .denyAll())
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .build();
    }

    @Bean
    UserDetailsService closedUserStore() {
        return username -> {
            throw new UsernameNotFoundException("Authentication is not implemented");
        };
    }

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
