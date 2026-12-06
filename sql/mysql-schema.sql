-- ============================================================
-- Database utama server Sinar Mart POS (MySQL 8)
-- Jalankan: mysql -u root -p < sql/mysql-schema.sql
-- ============================================================
CREATE DATABASE IF NOT EXISTS sinarmart_server
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE sinarmart_server;

CREATE TABLE IF NOT EXISTS server_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    entity_type VARCHAR(20) NOT NULL,
    idempotency_key VARCHAR(80) NOT NULL UNIQUE,
    reference_number VARCHAR(50) NOT NULL,
    payload LONGTEXT NOT NULL,
    received_at VARCHAR(40) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS server_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    idempotency_key VARCHAR(80),
    event VARCHAR(40) NOT NULL,
    message VARCHAR(500),
    created_at VARCHAR(40) NOT NULL
) ENGINE=InnoDB;
