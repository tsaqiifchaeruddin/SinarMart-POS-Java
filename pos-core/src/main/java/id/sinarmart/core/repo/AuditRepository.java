package id.sinarmart.core.repo;

import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.AuditLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AuditRepository {
    public void log(Connection connection, String aktor, String aksi, String detail) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO audit_log(aktor,aksi,detail,waktu) VALUES(?,?,?,?)")) {
            ps.setString(1, aktor);
            ps.setString(2, aksi);
            ps.setString(3, detail);
            ps.setString(4, TimeUtil.formatIso(TimeUtil.now()));
            ps.executeUpdate();
        }
    }

    public List<AuditLog> recent(Connection connection, int limit) throws SQLException {
        List<AuditLog> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM audit_log ORDER BY id DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLog log = new AuditLog();
                    log.setId(rs.getLong("id"));
                    log.setAktor(rs.getString("aktor"));
                    log.setAksi(rs.getString("aksi"));
                    log.setDetail(rs.getString("detail"));
                    log.setWaktu(TimeUtil.parseIso(rs.getString("waktu")));
                    list.add(log);
                }
            }
        }
        return list;
    }
}
