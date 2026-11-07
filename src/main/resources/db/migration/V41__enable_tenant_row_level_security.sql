DO $$
DECLARE
    tenant_table RECORD;
BEGIN
    FOR tenant_table IN
        SELECT DISTINCT c.table_name
        FROM information_schema.columns AS c
        JOIN information_schema.tables AS t
          USING (table_catalog, table_schema, table_name)
        WHERE c.table_schema = current_schema()
          AND c.column_name = 'tenant_id'
          AND t.table_type = 'BASE TABLE'
    LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', tenant_table.table_name);
        EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', tenant_table.table_name);
        IF tenant_table.table_name = 'app_users' THEN
            EXECUTE format(
                'CREATE POLICY tenant_isolation ON %I USING (tenant_id = NULLIF(current_setting(''app.tenant_id'', true), '''')::uuid OR id = NULLIF(current_setting(''app.auth_user_id'', true), '''')::uuid OR lower(email) = lower(NULLIF(current_setting(''app.auth_email'', true), ''''))) WITH CHECK (tenant_id = NULLIF(current_setting(''app.tenant_id'', true), '''')::uuid)',
                tenant_table.table_name
            );
        ELSE
            EXECUTE format(
                'CREATE POLICY tenant_isolation ON %I USING (tenant_id = NULLIF(current_setting(''app.tenant_id'', true), '''')::uuid) WITH CHECK (tenant_id = NULLIF(current_setting(''app.tenant_id'', true), '''')::uuid)',
                tenant_table.table_name
            );
        END IF;
    END LOOP;
END $$;
