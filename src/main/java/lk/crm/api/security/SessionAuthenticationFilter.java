package lk.crm.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import lk.crm.api.tenant.AuthenticatedTenant;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class SessionAuthenticationFilter extends OncePerRequestFilter {
    private final SessionTokenRepository sessions;
    private final AuthenticatedUserLookup users;

    public SessionAuthenticationFilter(SessionTokenRepository sessions, AuthenticatedUserLookup users) {
        this.sessions = sessions;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String raw = header.substring(7).trim();
            sessions.findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(AuthService.hash(raw), Instant.now())
                    .flatMap(session -> users.findById(session.getUserId()).map(user -> new Object[] {session, user}))
                    .ifPresent(values -> {
                        var user = (lk.crm.api.tenant.AppUser) values[1];
                        if ("SUSPENDED".equals(user.getStatus()) || "DEACTIVATED".equals(user.getStatus())) return;
                        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                                user.getId(),
                                null,
                                java.util.List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())));
                        authentication.setDetails(new AuthenticatedTenant(user.getTenantId(), user.getId()));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    });
        }
        chain.doFilter(request, response);
    }
}
