package id.sinarmart.server;

import id.sinarmart.common.error.DatabaseException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Database server utama. Default MySQL; mode SQLite disediakan untuk demo lokal tanpa MySQL. */
public class ServerDatabase {
    private final String url;
    private final String user;
    private final String password;

    public ServerDatabase(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
        try {
            Class.forName(isSqlite() ? "org.sqlite.JDBC" : "com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new DatabaseException("Driver database tidak ditemukan: " + e.getMessage(), e);
        }
    }

    public boolean isSqlite() {
        return url.startsWith("jdbc:sqlite:");
    }

    public Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public void initSchema() {
        String id = isSqlite()
                ? "id INTEGER PRIMARY KEY AUTOINCREMENT"
                : "id BIGINT AUTO_INCREMENT PRIMARY KEY";
        String createDocuments = "CREATE TABLE IF NOT EXISTS server_documents ("
                + id + ", "
                + "entity_type VARCHAR(20) NOT NULL, "
                + "idempotency_key VARCHAR(80) NOT NULL UNIQUE, "
                + "reference_number VARCHAR(50) NOT NULL, "
                + "payload " + (isSqlite() ? "TEXT" : "LONGTEXT") + " NOT NULL, "
                + "received_at VARCHAR(40) NOT NULL"
                + ")";
        String createLogs = "CREATE TABLE IF NOT EXISTS server_logs ("
                + id + ", "
                + "idempotency_key VARCHAR(80), "
                + "event VARCHAR(40) NOT NULL, "
                + "message VARCHAR(500), "
                + "created_at VARCHAR(40) NOT NULL"
                + ")";
        try (Connection connection = open(); Statement statement = connection.createStatement()) {
            statement.execute(createDocuments);
            statement.execute(createLogs);
        } catch (SQLException e) {
            throw new DatabaseException("Gagal menyiapkan database server: " + e.getMessage(), e);
        }
    }

    public String url() {
        return url;
    }

    public String mode() {
        return isSqlite() ? "SQLite (demo)" : "MySQL";
    }
}
