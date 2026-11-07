package lk.crm.api.tenant;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class TenantDatabaseContext {
    private final JdbcTemplate jdbcTemplate;

    public TenantDatabaseContext(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void setTenant(UUID tenantId) {
        jdbcTemplate.queryForObject("select set_config('app.tenant_id', ?, true)", String.class, tenantId.toString());
    }

    public void setAuthEmail(String email) {
        jdbcTemplate.queryForObject("select set_config('app.auth_email', ?, true)", String.class, email);
    }

    public void setAuthUser(UUID userId) {
        jdbcTemplate.queryForObject("select set_config('app.auth_user_id', ?, true)", String.class, userId.toString());
    }

    public void clearAuthLookups() {
        jdbcTemplate.queryForObject("select set_config('app.auth_email', '', true)", String.class);
        jdbcTemplate.queryForObject("select set_config('app.auth_user_id', '', true)", String.class);
    }
}
