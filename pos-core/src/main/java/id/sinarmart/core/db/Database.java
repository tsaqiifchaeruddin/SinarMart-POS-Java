package id.sinarmart.core.db;

import id.sinarmart.common.error.DatabaseException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {
    private final String url;

    public Database(String url) {
        this.url = url;
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new DatabaseException("Driver SQLite tidak ditemukan.", e);
        }
    }

    public String url() {
        return url;
    }

    public Connection open() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    public void initSchema() {
        try (Connection connection = open(); Statement statement = connection.createStatement()) {
            for (String sql : Schema.SQL.split(";")) {
                String clean = sql.trim();
                if (!clean.isEmpty()) {
                    statement.execute(clean);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Gagal membuat skema database lokal.", e);
        }
    }

    public <T> T read(ThrowingFunction<Connection, T> work) {
        try (Connection connection = open()) {
            return work.apply(connection);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new DatabaseException("Query database lokal gagal.", e);
        }
    }

    public <T> T inTransaction(ThrowingFunction<Connection, T> work) {
        try (Connection connection = open()) {
            connection.setAutoCommit(false);
            try {
                T result = work.apply(connection);
                connection.commit();
                return result;
            } catch (Exception e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                if (e instanceof RuntimeException runtime) {
                    throw runtime;
                }
                throw new DatabaseException("Transaksi database gagal.", e);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Koneksi database lokal gagal.", e);
        }
    }

    public interface ThrowingFunction<T, R> {
        R apply(T value) throws Exception;
    }
}
