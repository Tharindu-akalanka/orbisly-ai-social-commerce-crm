package lk.crm.api.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named = "CRM_PG_TEST_URL", matches = ".+")
class PostgresSecurityIntegrationTest {
    private static final String APP_USER = "crm_app";
    private static final String APP_PASSWORD = "crm-integration-app-password";
    private static String url;
    private static String migrationUser;
    private static String migrationPassword;

    @BeforeAll
    static void migrateAndPrepareAppRole() throws Exception {
        url = System.getenv("CRM_PG_TEST_URL");
        migrationUser = System.getenv().getOrDefault("CRM_PG_MIGRATION_USER", "crm");
        migrationPassword = System.getenv().getOrDefault("CRM_PG_MIGRATION_PASSWORD", "change-me-for-local-only");
        Flyway.configure()
                .dataSource(url, migrationUser, migrationPassword)
                .load()
                .migrate();
        try (Connection connection = adminConnection();
                Statement statement = connection.createStatement()) {
            boolean exists;
            try (ResultSet result = statement.executeQuery("SELECT 1 FROM pg_roles WHERE rolname = 'crm_app'")) {
                exists = result.next();
            }
            if (!exists)
                statement.execute(
                        "CREATE ROLE crm_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOINHERIT NOREPLICATION NOBYPASSRLS PASSWORD '"
                                + APP_PASSWORD + "'");
            else
                statement.execute(
                        "ALTER ROLE crm_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOINHERIT NOREPLICATION NOBYPASSRLS PASSWORD '"
                                + APP_PASSWORD + "'");
            statement.execute("GRANT CONNECT ON DATABASE crm TO crm_app");
            statement.execute("GRANT USAGE ON SCHEMA public TO crm_app");
            statement.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO crm_app");
            statement.execute("GRANT USAGE, SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA public TO crm_app");
        }
    }

    @Test
    void applicationRoleCannotReadOrWriteAnotherTenantInboxRow() throws Exception {
        UUID tenantA = createTenant();
        UUID tenantB = createTenant();
        UUID eventA = UUID.randomUUID();
        UUID eventB = UUID.randomUUID();
        insertInboxAsMigrator(tenantA, eventA);
        insertInboxAsMigrator(tenantB, eventB);

        try (Connection connection = appConnection()) {
            connection.setAutoCommit(false);
            setTenant(connection, tenantA);
            assertEquals(1, countVisibleInbox(connection));
            assertThrows(SQLException.class, () -> insertInbox(connection, tenantB, UUID.randomUUID()));
            connection.rollback();
        }
        try (Connection connection = adminConnection();
                Statement statement = connection.createStatement();
                ResultSet result =
                        statement.executeQuery("SELECT rolsuper, rolbypassrls FROM pg_roles WHERE rolname='crm_app'")) {
            assertTrue(result.next());
            assertFalse(result.getBoolean(1));
            assertFalse(result.getBoolean(2));
        }
    }

    @Test
    void reviewsAreTenantIsolatedAndCannotReferenceAnotherTenantsOrder() throws Exception {
        UUID tenantA = createTenant();
        UUID tenantB = createTenant();
        UUID customer = UUID.randomUUID();
        UUID order = UUID.randomUUID();
        try (Connection connection = adminConnection()) {
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO customers(id,tenant_id,display_name,preferred_language,status,created_at) VALUES (?,?,'Review customer','en','ACTIVE',CURRENT_TIMESTAMP)")) {
                insert.setObject(1, customer);
                insert.setObject(2, tenantA);
                insert.executeUpdate();
            }
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO sales_orders(id,tenant_id,customer_id,currency,subtotal_minor,total_minor,status,payment_status,created_at,updated_at) VALUES (?,?,?,'LKR',1000,1000,'DELIVERED','PAID',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)")) {
                insert.setObject(1, order);
                insert.setObject(2, tenantA);
                insert.setObject(3, customer);
                insert.executeUpdate();
            }
            insertReview(connection, tenantA, customer, order);
        }
        try (Connection connection = appConnection()) {
            connection.setAutoCommit(false);
            setTenant(connection, tenantB);
            try (Statement statement = connection.createStatement();
                    ResultSet rows = statement.executeQuery("SELECT count(*) FROM customer_reviews")) {
                rows.next();
                assertEquals(0, rows.getInt(1));
            }
            assertSqlState("23503", () -> insertReview(connection, tenantB, customer, order));
            connection.rollback();
        }
        try (Connection connection = appConnection()) {
            connection.setAutoCommit(false);
            setTenant(connection, tenantA);
            try (Statement statement = connection.createStatement();
                    ResultSet rows = statement.executeQuery("SELECT comment FROM customer_reviews")) {
                assertTrue(rows.next());
                assertEquals("Private review", rows.getString(1));
                assertFalse(rows.next());
            }
            connection.rollback();
        }
    }

    private static void insertReview(Connection connection, UUID tenant, UUID customer, UUID order)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO customer_reviews(id,tenant_id,customer_id,order_id,rating,comment,source,recorded_at) VALUES (?,?,?,?,5,'Private review','OWNER_RECORDED',CURRENT_TIMESTAMP)")) {
            statement.setObject(1, UUID.randomUUID());
            statement.setObject(2, tenant);
            statement.setObject(3, customer);
            statement.setObject(4, order);
            statement.executeUpdate();
        }
    }

    @Test
    void concurrentDuplicateConsumerEventsCreateOnlyOneInboxReceipt() throws Exception {
        UUID tenantId = createTenant();
        UUID eventId = UUID.randomUUID();
        CountDownLatch secondStarted = new CountDownLatch(1);
        var executor = Executors.newSingleThreadExecutor();
        try (Connection first = appConnection();
                Connection second = appConnection()) {
            first.setAutoCommit(false);
            setTenant(first, tenantId);
            int firstInsert = insertInbox(first, tenantId, eventId);

            var secondInsertFuture = executor.submit(() -> {
                second.setAutoCommit(false);
                setTenant(second, tenantId);
                secondStarted.countDown();
                int inserted = insertInbox(second, tenantId, eventId);
                second.commit();
                return inserted;
            });
            assertTrue(secondStarted.await(5, TimeUnit.SECONDS));
            first.commit();
            int secondInsert = secondInsertFuture.get(10, TimeUnit.SECONDS);
            assertEquals(1, firstInsert + secondInsert);
            setTenant(first, tenantId);
            assertEquals(1, countInbox(first, tenantId));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void auditTableRejectsUpdateDeleteAndTruncate() throws Exception {
        UUID tenantId = createTenant();
        UUID auditId = UUID.randomUUID();
        try (Connection connection = adminConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO audit_events (id, tenant_id, action, entity_type, metadata, occurred_at) VALUES (?, ?, 'TEST', 'TEST', '{}'::jsonb, ?)"); ) {
            statement.setObject(1, auditId);
            statement.setObject(2, tenantId);
            statement.setTimestamp(3, Timestamp.from(Instant.now()));
            statement.executeUpdate();
        }

        assertSqlState("55000", () -> {
            try (Connection connection = adminConnection();
                    Statement statement = connection.createStatement()) {
                statement.execute("UPDATE audit_events SET action='CHANGED' WHERE id='" + auditId + "'");
            }
        });
        assertSqlState("55000", () -> {
            try (Connection connection = adminConnection();
                    Statement statement = connection.createStatement()) {
                statement.execute("DELETE FROM audit_events WHERE id='" + auditId + "'");
            }
        });
        assertSqlState("55000", () -> {
            try (Connection connection = adminConnection();
                    Statement statement = connection.createStatement()) {
                statement.execute("TRUNCATE audit_events");
            }
        });
    }

    @Test
    void tenantTablesAreForcedThroughRls() throws Exception {
        try (Connection connection = adminConnection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        "SELECT relrowsecurity, relforcerowsecurity FROM pg_class WHERE oid='consumer_inbox'::regclass")) {
            assertTrue(result.next());
            assertTrue(result.getBoolean(1));
            assertTrue(result.getBoolean(2));
        }
    }

    @Test
    void authenticationFailureAuditCanBeCommittedOnlyInsideResolvedTenantContext() throws Exception {
        UUID tenantA = createTenant();
        UUID tenantB = createTenant();
        UUID userId = UUID.randomUUID();
        String email = "rls-login-" + userId + "@example.test";
        insertUserAsMigrator(tenantA, userId, email);

        try (Connection connection = appConnection()) {
            connection.setAutoCommit(false);
            setConfig(connection, "app.auth_email", email);
            try (PreparedStatement query =
                    connection.prepareStatement("SELECT tenant_id FROM app_users WHERE email=?")) {
                query.setString(1, email);
                try (ResultSet result = query.executeQuery()) {
                    assertTrue(result.next());
                    assertEquals(tenantA, result.getObject(1, UUID.class));
                }
            }
            setTenant(connection, tenantA);
            insertLoginFailureAudit(connection, tenantA, userId);
            connection.commit();
        }

        try (Connection connection = appConnection()) {
            connection.setAutoCommit(false);
            setTenant(connection, tenantA);
            assertEquals(1, countLoginFailureAudits(connection, tenantA, userId));
            assertThrows(SQLException.class, () -> insertLoginFailureAudit(connection, tenantB, userId));
            connection.rollback();
        }
    }

    private static Connection adminConnection() throws SQLException {
        return DriverManager.getConnection(url, migrationUser, migrationPassword);
    }

    private static Connection appConnection() throws SQLException {
        return DriverManager.getConnection(url, APP_USER, APP_PASSWORD);
    }

    private static UUID createTenant() throws SQLException {
        UUID tenantId = UUID.randomUUID();
        try (Connection connection = adminConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO tenants (id, business_name, currency, status, created_at) VALUES (?, 'Integration Tenant', 'LKR', 'ACTIVE', CURRENT_TIMESTAMP)")) {
            statement.setObject(1, tenantId);
            statement.executeUpdate();
        }
        return tenantId;
    }

    private static void insertInboxAsMigrator(UUID tenantId, UUID eventId) throws SQLException {
        try (Connection connection = adminConnection()) {
            insertInbox(connection, tenantId, eventId);
        }
    }

    private static void insertUserAsMigrator(UUID tenantId, UUID userId, String email) throws SQLException {
        try (Connection connection = adminConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO app_users (id, tenant_id, full_name, email, password_hash, role, status, created_at) "
                                + "VALUES (?, ?, 'Integration User', ?, 'test-hash', 'TENANT_OWNER', 'ACTIVE', CURRENT_TIMESTAMP)")) {
            statement.setObject(1, userId);
            statement.setObject(2, tenantId);
            statement.setString(3, email);
            statement.executeUpdate();
        }
    }

    private static void insertLoginFailureAudit(Connection connection, UUID tenantId, UUID userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO audit_events (id, tenant_id, action, entity_type, entity_id, metadata, occurred_at) "
                        + "VALUES (?, ?, 'AUTH_LOGIN_FAILED', 'APP_USER', ?, '{\"reason\":\"INVALID_CREDENTIALS\"}'::jsonb, CURRENT_TIMESTAMP)")) {
            statement.setObject(1, UUID.randomUUID());
            statement.setObject(2, tenantId);
            statement.setObject(3, userId);
            statement.executeUpdate();
        }
    }

    private static int countLoginFailureAudits(Connection connection, UUID tenantId, UUID userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT count(*) FROM audit_events WHERE tenant_id=? AND entity_id=? AND action='AUTH_LOGIN_FAILED'")) {
            statement.setObject(1, tenantId);
            statement.setObject(2, userId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private static int insertInbox(Connection connection, UUID tenantId, UUID eventId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO consumer_inbox (id, tenant_id, event_id, event_type, payload, status, received_at) "
                        + "VALUES (?, ?, ?, 'TEST', '{}'::jsonb, 'PROCESSING', CURRENT_TIMESTAMP) ON CONFLICT (tenant_id, event_id) DO NOTHING")) {
            statement.setObject(1, UUID.randomUUID());
            statement.setObject(2, tenantId);
            statement.setObject(3, eventId);
            return statement.executeUpdate();
        }
    }

    private static int countInbox(Connection connection, UUID tenantId) throws SQLException {
        try (PreparedStatement statement =
                connection.prepareStatement("SELECT count(*) FROM consumer_inbox WHERE tenant_id=?")) {
            statement.setObject(1, tenantId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private static int countVisibleInbox(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery("SELECT count(*) FROM consumer_inbox")) {
            result.next();
            return result.getInt(1);
        }
    }

    private static void setTenant(Connection connection, UUID tenantId) throws SQLException {
        setConfig(connection, "app.tenant_id", tenantId.toString());
    }

    private static void setConfig(Connection connection, String setting, String value) throws SQLException {
        if (!"app.tenant_id".equals(setting) && !"app.auth_email".equals(setting)) {
            throw new IllegalArgumentException("Unsupported test setting");
        }
        try (PreparedStatement statement = connection.prepareStatement("SELECT set_config(?, ?, true)")) {
            statement.setString(1, setting);
            statement.setString(2, value);
            statement.execute();
        }
    }

    private static void assertSqlState(String state, SqlAction action) {
        SQLException exception = assertThrows(SQLException.class, action::run);
        assertEquals(state, exception.getSQLState());
    }

    @FunctionalInterface
    private interface SqlAction {
        void run() throws SQLException;
    }
}
