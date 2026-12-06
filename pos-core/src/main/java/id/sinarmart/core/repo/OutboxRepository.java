package id.sinarmart.core.repo;

import id.sinarmart.common.model.JenisDokumen;
import id.sinarmart.common.model.StatusSync;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.OutboxItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class OutboxRepository {
    public long insert(Connection connection, OutboxItem item) throws SQLException {
        String sql = "INSERT INTO outbox(jenis,ref_id,idempotency_key,payload,status,attempts,created_at) VALUES(?,?,?,?,?,0,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, item.getJenis().name());
            ps.setLong(2, item.getRefId());
            ps.setString(3, item.getIdempotencyKey());
            ps.setString(4, item.getPayload());
            ps.setString(5, item.getStatus().name());
            ps.setString(6, TimeUtil.formatIso(item.getCreatedAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public List<OutboxItem> findReady(Connection connection, LocalDateTime now, int limit) throws SQLException {
        List<OutboxItem> list = new ArrayList<>();
        String sql = "SELECT * FROM outbox WHERE status IN ('MENUNGGU','GAGAL') AND (next_attempt IS NULL OR next_attempt <= ?) ORDER BY id LIMIT ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, TimeUtil.formatIso(now));
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public List<OutboxItem> findAll(Connection connection) throws SQLException {
        List<OutboxItem> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM outbox ORDER BY id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public int countPending(Connection connection) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM outbox WHERE status IN ('MENUNGGU','GAGAL')");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public void markSent(Connection connection, long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE outbox SET status='TERKIRIM', sent_at=?, last_error=NULL WHERE id=?")) {
            ps.setString(1, TimeUtil.formatIso(TimeUtil.now()));
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void markFailed(Connection connection, long id, int attempts, String error, LocalDateTime next) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE outbox SET status='GAGAL', attempts=?, last_error=?, next_attempt=? WHERE id=?")) {
            ps.setInt(1, attempts);
            ps.setString(2, error);
            ps.setString(3, TimeUtil.formatIso(next));
            ps.setLong(4, id);
            ps.executeUpdate();
        }
    }

    public void resetToPending(Connection connection, long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("UPDATE outbox SET status='MENUNGGU' WHERE id=?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    private OutboxItem map(ResultSet rs) throws SQLException {
        OutboxItem item = new OutboxItem();
        item.setId(rs.getLong("id"));
        item.setJenis(JenisDokumen.valueOf(rs.getString("jenis")));
        item.setRefId(rs.getLong("ref_id"));
        item.setIdempotencyKey(rs.getString("idempotency_key"));
        item.setPayload(rs.getString("payload"));
        item.setStatus(StatusSync.valueOf(rs.getString("status")));
        item.setAttempts(rs.getInt("attempts"));
        item.setLastError(rs.getString("last_error"));
        item.setNextAttempt(TimeUtil.parseIso(rs.getString("next_attempt")));
        item.setCreatedAt(TimeUtil.parseIso(rs.getString("created_at")));
        item.setSentAt(TimeUtil.parseIso(rs.getString("sent_at")));
        return item;
    }
}
