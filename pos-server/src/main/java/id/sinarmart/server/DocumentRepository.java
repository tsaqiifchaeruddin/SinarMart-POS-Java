package id.sinarmart.server;

import id.sinarmart.common.dto.ServerDocument;
import id.sinarmart.common.dto.ServerLogRow;
import id.sinarmart.common.util.TimeUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DocumentRepository {
    private final ServerDatabase db;

    public DocumentRepository(ServerDatabase db) {
        this.db = db;
    }

    public SaveResult save(String entityType, String idempotencyKey, String referenceNumber, String payload)
            throws SQLException {
        try (Connection connection = db.open()) {
            connection.setAutoCommit(false);
            try {
                Optional<ServerDocument> existing = findByKey(connection, idempotencyKey);
                if (existing.isPresent()) {
                    connection.commit();
                    return new SaveResult(existing.get(), true);
                }
                String sql = "INSERT INTO server_documents(entity_type,idempotency_key,reference_number,payload,received_at) "
                        + "VALUES(?,?,?,?,?)";
                try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, entityType);
                    ps.setString(2, idempotencyKey);
                    ps.setString(3, referenceNumber);
                    ps.setString(4, payload);
                    ps.setString(5, TimeUtil.formatDateTime(TimeUtil.now()));
                    ps.executeUpdate();
                    long id = 0;
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            id = keys.getLong(1);
                        }
                    }
                    ServerDocument doc = new ServerDocument();
                    doc.id = id;
                    doc.entityType = entityType;
                    doc.idempotencyKey = idempotencyKey;
                    doc.referenceNumber = referenceNumber;
                    doc.payload = payload;
                    doc.receivedAt = TimeUtil.formatDateTime(TimeUtil.now());
                    connection.commit();
                    return new SaveResult(doc, false);
                }
            } catch (SQLException e) {
                connection.rollback();
                Optional<ServerDocument> existing = findByKey(connection, idempotencyKey);
                if (existing.isPresent()) {
                    return new SaveResult(existing.get(), true);
                }
                throw e;
            }
        }
    }

    private Optional<ServerDocument> findByKey(Connection connection, String key) throws SQLException {
        String sql = "SELECT * FROM server_documents WHERE idempotency_key=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                ServerDocument doc = new ServerDocument();
                doc.id = rs.getLong("id");
                doc.entityType = rs.getString("entity_type");
                doc.idempotencyKey = rs.getString("idempotency_key");
                doc.referenceNumber = rs.getString("reference_number");
                doc.payload = rs.getString("payload");
                doc.receivedAt = rs.getString("received_at");
                return Optional.of(doc);
            }
        }
    }

    public void log(String idempotencyKey, String event, String message) {
        try (Connection connection = db.open();
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO server_logs(idempotency_key,event,message,created_at) VALUES(?,?,?,?)")) {
            ps.setString(1, idempotencyKey);
            ps.setString(2, event);
            ps.setString(3, message);
            ps.setString(4, TimeUtil.formatDateTime(TimeUtil.now()));
            ps.executeUpdate();
        } catch (SQLException ignored) {
            // Log server tidak boleh menggagalkan penerimaan dokumen.
        }
    }

    public List<ServerDocument> recentDocuments(int limit) throws SQLException {
        List<ServerDocument> list = new ArrayList<>();
        try (Connection connection = db.open();
             PreparedStatement ps = connection.prepareStatement(
                     "SELECT * FROM server_documents ORDER BY id DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ServerDocument doc = new ServerDocument();
                    doc.id = rs.getLong("id");
                    doc.entityType = rs.getString("entity_type");
                    doc.idempotencyKey = rs.getString("idempotency_key");
                    doc.referenceNumber = rs.getString("reference_number");
                    doc.payload = rs.getString("payload");
                    doc.receivedAt = rs.getString("received_at");
                    list.add(doc);
                }
            }
        }
        return list;
    }

    public List<ServerLogRow> recentLogs(int limit) throws SQLException {
        List<ServerLogRow> list = new ArrayList<>();
        try (Connection connection = db.open();
             PreparedStatement ps = connection.prepareStatement(
                     "SELECT * FROM server_logs ORDER BY id DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ServerLogRow row = new ServerLogRow();
                    row.id = rs.getLong("id");
                    row.idempotencyKey = rs.getString("idempotency_key");
                    row.event = rs.getString("event");
                    row.message = rs.getString("message");
                    row.createdAt = rs.getString("created_at");
                    list.add(row);
                }
            }
        }
        return list;
    }

    public long countDocuments() throws SQLException {
        try (Connection connection = db.open();
             PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM server_documents");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0;
        }
    }

    public record SaveResult(ServerDocument document, boolean duplicate) {
    }
}
