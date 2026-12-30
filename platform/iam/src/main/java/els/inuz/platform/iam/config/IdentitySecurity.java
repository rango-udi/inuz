package els.inuz.platform.iam.config;

import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.iam.adapter.http.*;
import els.inuz.platform.iam.application.*;
import els.inuz.platform.iam.contract.error.IamError;
import els.inuz.platform.iam.contract.identity.CurrentUser;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Builds the stateless servlet security chain for JSON identity endpoints and authenticated
 * GraphQL.
 *
 * <p>Validated JWT claims are checked against active token families and memberships on every
 * request. Health GET endpoints remain available; other unlisted requests are denied. The
 * connection address, not a client-supplied forwarding header, supplies IP request keys.
 */
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
class IdentitySecurity {
    /**
     * Registers operational/body guards before bearer authentication, then checks all X-Tenant-Id
     * header values and user-scoped limits after authentication. Form login, basic auth, sessions,
     * request caching and cookie-style logout are disabled.
     */
    @Bean
    SecurityFilterChain platformChain(
            HttpSecurity http,
            IdentityService identity,
            IdentityOptions options,
            RequestLimits limits,
            HttpErrors errors,
            els.inuz.platform.core.contract.operation.OperationalGuard operational,
            @Value("${inuz.graphql.max-query-bytes}") int maximum)
            throws Exception {
        http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .logout(l -> l.disable())
                .requestCache(c -> c.disable())
                .authorizeHttpRequests(
                        a ->
                                a.requestMatchers(
                                                org.springframework.http.HttpMethod.GET,
                                                "/actuator/health",
                                                "/actuator/health/readiness",
                                                "/actuator/health/liveness")
                                        .permitAll()
                                        .requestMatchers(
                                                org.springframework.http.HttpMethod.POST,
                                                "/auth/login",
                                                "/auth/register",
                                                "/auth/refresh",
                                                "/auth/logout")
                                        .permitAll()
                                        .requestMatchers(
                                                org.springframework.http.HttpMethod.POST,
                                                "/graphql",
                                                "/iam/members")
                                        .authenticated()
                                        .anyRequest()
                                        .denyAll())
                .exceptionHandling(
                        e ->
                                e.authenticationEntryPoint(
                                                (q, s, x) ->
                                                        errors.write(
                                                                q, s, 401, IamError.AUTHENTICATION))
                                        .accessDeniedHandler(
                                                (q, s, x) ->
                                                        errors.write(q, s, 403, IamError.DENIED)))
                .oauth2ResourceServer(
                        o ->
                                o.authenticationEntryPoint(
                                                (q, s, x) ->
                                                        errors.write(q, s, 401, IamError.TOKEN))
                                        .jwt(
                                                j ->
                                                        j.jwtAuthenticationConverter(
                                                                jwt -> {
                                                                    try {
                                                                        CurrentUser user =
                                                                                identity
                                                                                        .authenticate(
                                                                                                UUID
                                                                                                        .fromString(
                                                                                                                jwt
                                                                                                                        .getSubject()),
                                                                                                jwt
                                                                                                        .getClaimAsString(
                                                                                                                "tenant_id"),
                                                                                                UUID
                                                                                                        .fromString(
                                                                                                                jwt
                                                                                                                        .getClaimAsString(
                                                                                                                                "sid")));
                                                                        return UsernamePasswordAuthenticationToken
                                                                                .authenticated(
                                                                                        user,
                                                                                        null,
                                                                                        user
                                                                                                .permissions()
                                                                                                .stream()
                                                                                                .map(
                                                                                                        SimpleGrantedAuthority
                                                                                                                ::new)
                                                                                                .toList());
                                                                    } catch (IllegalArgumentException
                                                                            | BusinessException
                                                                                    ex) {
                                                                        throw new OAuth2AuthenticationException(
                                                                                new OAuth2Error(
                                                                                        "invalid_token"));
                                                                    }
                                                                })));
        http.addFilterBefore(
                new RequestGuard(maximum, limits, errors, operational),
                BearerTokenAuthenticationFilter.class);
        http.addFilterAfter(
                new OncePerRequestFilter() {
                    /**
                     * For an authenticated CurrentUser, rejects conflicting tenant headers and
                     * exhausted user/tenant/IP buckets before allowing the request to continue.
                     */
                    protected void doFilterInternal(
                            HttpServletRequest q, HttpServletResponse s, FilterChain chain)
                            throws IOException, ServletException {
                        var auth = SecurityContextHolder.getContext().getAuthentication();
                        if (auth != null && auth.getPrincipal() instanceof CurrentUser user) {
                            var headers = q.getHeaders("X-Tenant-Id");
                            if (headers != null) {
                                while (headers.hasMoreElements()) {
                                    if (!user.tenantId().equals(headers.nextElement())) {
                                        errors.write(q, s, 403, () -> "INUZ-TENANCY-E0002");
                                        return;
                                    }
                                }
                            }
                            if (!limits.allow(
                                    "user:"
                                            + user.tenantId()
                                            + ":"
                                            + user.id()
                                            + ":"
                                            + q.getRemoteAddr(),
                                    false)) {
                                s.setHeader("Retry-After", Long.toString(limits.retryAfter(false)));
                                errors.write(q, s, 429, IamError.RATE_LIMIT);
                                return;
                            }
                        }
                        chain.doFilter(q, s);
                    }
                },
                BearerTokenAuthenticationFilter.class);
        return http.build();
    }
}
