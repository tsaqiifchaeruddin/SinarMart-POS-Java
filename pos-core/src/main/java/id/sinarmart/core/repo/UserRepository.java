package id.sinarmart.core.repo;

import id.sinarmart.common.model.Role;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.Pengguna;
import id.sinarmart.core.model.PenggunaFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserRepository {
    public Optional<Pengguna> findByUsername(Connection connection, String username) throws SQLException {
        String sql = "SELECT * FROM pengguna WHERE lower(username) = lower(?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Pengguna> findById(Connection connection, long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM pengguna WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public List<Pengguna> findAll(Connection connection) throws SQLException {
        List<Pengguna> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM pengguna ORDER BY role, nama");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public long insert(Connection connection, String username, String hash, String nama, Role role) throws SQLException {
        String sql = "INSERT INTO pengguna(username, password_hash, nama, role, aktif, created_at) VALUES(?,?,?,?,1,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, hash);
            ps.setString(3, nama);
            ps.setString(4, role.name());
            ps.setString(5, TimeUtil.formatIso(TimeUtil.now()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public void updatePassword(Connection connection, long id, String hash) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("UPDATE pengguna SET password_hash = ? WHERE id = ?")) {
            ps.setString(1, hash);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void setAktif(Connection connection, long id, boolean aktif) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("UPDATE pengguna SET aktif = ? WHERE id = ?")) {
            ps.setInt(1, aktif ? 1 : 0);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void updateNama(Connection connection, long id, String nama) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("UPDATE pengguna SET nama = ? WHERE id = ?")) {
            ps.setString(1, nama);
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    private Pengguna map(ResultSet rs) throws SQLException {
        return PenggunaFactory.buat(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("nama"),
                Role.valueOf(rs.getString("role")),
                rs.getInt("aktif") == 1
        );
    }

    public LocalDateTime lastLogin(Connection connection, long id) {
        return null;
    }
}
