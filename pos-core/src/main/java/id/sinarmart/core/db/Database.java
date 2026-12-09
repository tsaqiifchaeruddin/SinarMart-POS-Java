package id.sinarmart.core.db;

import id.sinarmart.common.error.DatabaseException;
import id.sinarmart.common.util.TimeUtil;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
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
            pastikanBarcodeUnik(connection);
            pastikanKolomQtyDiganti(connection);
        } catch (SQLException e) {
            throw new DatabaseException("Gagal membuat skema database lokal.", e);
        }
    }

    /**
     * Barcode bersifat opsional, tetapi bila diisi harus unik. Data lama yang
     * terlanjur memiliki barcode ganda dibersihkan dengan mempertahankan satu
     * barcode dan mengosongkan sisanya agar aplikasi tetap dapat dibuka.
     */
    private void pastikanBarcodeUnik(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE barang SET barcode=NULL WHERE barcode IS NOT NULL AND trim(barcode)=''");
            int dibersihkan = statement.executeUpdate(
                    "UPDATE barang SET barcode=NULL WHERE barcode IS NOT NULL "
                            + "AND id NOT IN (SELECT MIN(id) FROM barang WHERE barcode IS NOT NULL GROUP BY barcode)");
            statement.execute("CREATE UNIQUE INDEX IF NOT EXISTS ux_barang_barcode "
                    + "ON barang(barcode) WHERE barcode IS NOT NULL");
            if (dibersihkan > 0) {
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO audit_log(aktor,aksi,detail,waktu) VALUES(?,?,?,?)")) {
                    ps.setString(1, "SISTEM");
                    ps.setString(2, "KOREKSI_BARCODE_GANDA");
                    ps.setString(3, dibersihkan + " barcode ganda dikosongkan agar tetap unik");
                    ps.setString(4, TimeUtil.formatIso(TimeUtil.now()));
                    ps.executeUpdate();
                }
            }
        }
    }

    /** Migrasi ringan untuk database lama yang belum memiliki kolom qty_diganti. */
    private void pastikanKolomQtyDiganti(Connection connection) throws SQLException {
        boolean ada = false;
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("PRAGMA table_info(detail_penerimaan)")) {
            while (rs.next()) {
                if ("qty_diganti".equalsIgnoreCase(rs.getString("name"))) {
                    ada = true;
                    break;
                }
            }
        }
        if (!ada) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE detail_penerimaan ADD COLUMN qty_diganti INTEGER NOT NULL DEFAULT 0");
            }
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
