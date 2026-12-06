package id.sinarmart.core.repo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class SettingsRepository {
    public String get(Connection connection, String kunci, String fallback) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT nilai FROM pengaturan WHERE kunci=?")) {
            ps.setString(1, kunci);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : fallback;
            }
        }
    }

    public Map<String, String> getAll(Connection connection) throws SQLException {
        Map<String, String> map = new LinkedHashMap<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT kunci,nilai FROM pengaturan ORDER BY kunci");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("kunci"), rs.getString("nilai"));
            }
        }
        return map;
    }

    public void set(Connection connection, String kunci, String nilai) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO pengaturan(kunci,nilai) VALUES(?,?) ON CONFLICT(kunci) DO UPDATE SET nilai=excluded.nilai")) {
            ps.setString(1, kunci);
            ps.setString(2, nilai);
            ps.executeUpdate();
        }
    }

    public double getDouble(Connection connection, String kunci, double fallback) throws SQLException {
        String value = get(connection, kunci, null);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
