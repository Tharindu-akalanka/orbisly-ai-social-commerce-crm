package lk.crm.api.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SessionAuthenticationFilter sessionAuthenticationFilter(
            SessionTokenRepository sessions, AuthenticatedUserLookup users) {
        return new SessionAuthenticationFilter(sessions, users);
    }

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, SessionAuthenticationFilter sessionFilter) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .headers(headers -> headers.contentSecurityPolicy(
                                csp -> csp.policyDirectives("default-src 'self'; script-src 'self'; "
                                        + "style-src 'self' https://fonts.googleapis.com; "
                                        + "img-src 'self' data:; "
                                        + "connect-src 'self'; "
                                        + "font-src 'self' data: https://fonts.gstatic.com; "
                                        + "object-src 'none'; "
                                        + "frame-ancestors 'none'; base-uri 'self'; form-action 'self'"))
                        .frameOptions(frame -> frame.deny())
                        .referrerPolicy(referrer -> referrer.policy(
                                org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter
                                        .ReferrerPolicy.NO_REFERRER)))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers(
                                "/",
                                "/index.html",
                                "/styles.css",
                                "/app.mjs",
                                "/api.mjs",
                                "/setup.mjs",
                                "/i18n.mjs",
                                "/orders.mjs",
                                "/manifest.json",
                                "/icon-192.png",
                                "/icon-512.png",
                                "/api/v1/system/health",
                                "/actuator/health",
                                "/actuator/health/**",
                                "/api/v1/tenants",
                                "/api/v1/auth/login",
                                "/api/v1/auth/password-reset/request",
                                "/api/v1/auth/password-reset/confirm")
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .addFilterBefore(sessionFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
