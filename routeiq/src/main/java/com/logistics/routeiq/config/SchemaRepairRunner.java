package com.logistics.routeiq.config;

import java.sql.Connection;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Ensures newly added columns exist with safe defaults on pre-existing Neon PostgreSQL tables
 * without dropping or wiping any existing records.
 */
@Component
public class SchemaRepairRunner implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(SchemaRepairRunner.class);
	private final JdbcTemplate jdbcTemplate;
	private final DataSource dataSource;

	public SchemaRepairRunner(JdbcTemplate jdbcTemplate, DataSource dataSource) {
		this.jdbcTemplate = jdbcTemplate;
		this.dataSource = dataSource;
	}

	@Override
	public void run(ApplicationArguments args) {
		try (Connection conn = dataSource.getConnection()) {
			String product = conn.getMetaData().getDatabaseProductName();
			if (product == null || !product.toLowerCase().contains("postgres")) {
				return;
			}
			String[] statements = {
				"ALTER TABLE IF EXISTS users ADD COLUMN IF NOT EXISTS phone_number VARCHAR(30)",
				"ALTER TABLE IF EXISTS users ADD COLUMN IF NOT EXISTS address VARCHAR(255)",
				"ALTER TABLE IF EXISTS users ADD COLUMN IF NOT EXISTS enabled BOOLEAN NOT NULL DEFAULT TRUE",
				"ALTER TABLE IF EXISTS users ADD COLUMN IF NOT EXISTS account_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE'",
				"ALTER TABLE IF EXISTS users ADD COLUMN IF NOT EXISTS oauth_provider VARCHAR(30)",
				"ALTER TABLE IF EXISTS users ADD COLUMN IF NOT EXISTS oauth_subject VARCHAR(255)",
				"ALTER TABLE IF EXISTS users ADD COLUMN IF NOT EXISTS email_verified BOOLEAN NOT NULL DEFAULT FALSE",
				"ALTER TABLE IF EXISTS users ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP",
				"ALTER TABLE IF EXISTS users ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS license_number VARCHAR(100)",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS license_expiry_date DATE",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS license_verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS license_document_name VARCHAR(255)",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS license_document_ref VARCHAR(500)",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS license_document_uploaded_at TIMESTAMP",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS phone_number VARCHAR(30)",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS address VARCHAR(255)",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS emergency_contact VARCHAR(255)",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'UNAVAILABLE'",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS rejection_reason VARCHAR(1000)",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS approval_timestamp TIMESTAMP",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS approving_admin_id BIGINT",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP",
				"ALTER TABLE IF EXISTS drivers ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
			};
			for (String sql : statements) {
				jdbcTemplate.execute(sql);
			}
			log.info("PostgreSQL schema reconciliation completed safely.");
		} catch (Exception e) {
			log.warn("Schema reconciliation skipped or partially applied: {}", e.getMessage());
		}
	}
}
