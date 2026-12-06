package id.sinarmart.core.repo;

import id.sinarmart.common.model.KondisiBarang;
import id.sinarmart.common.model.MetodePembayaran;
import id.sinarmart.common.model.StatusRetur;
import id.sinarmart.common.model.StatusSync;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.DetailRetur;
import id.sinarmart.core.model.Retur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReturRepository {
    public long nextSequence(Connection connection, LocalDate date) throws SQLException {
        String key = "RTR-" + TimeUtil.TOKEN_DATE.format(date);
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO harian_counter(tanggal,last_seq) VALUES(?,1) "
                        + "ON CONFLICT(tanggal) DO UPDATE SET last_seq=last_seq+1 RETURNING last_seq")) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    public long insert(Connection connection, Retur retur) throws SQLException {
        String sql = "INSERT INTO retur(nomor,transaksi_id,trx_nomor,kasir_id,kasir_nama,shift_id,disetujui_oleh,waktu,alasan,total_refund,metode_refund,status,sync_status,idempotency_key) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, retur.getNomor());
            ps.setLong(2, retur.getTransaksiId());
            ps.setString(3, retur.getTrxNomor());
            ps.setLong(4, retur.getKasirId());
            ps.setString(5, retur.getKasirNama());
            if (retur.getShiftId() > 0) {
                ps.setLong(6, retur.getShiftId());
            } else {
                ps.setNull(6, Types.INTEGER);
            }
            ps.setString(7, retur.getDisetujuiOleh());
            ps.setString(8, TimeUtil.formatIso(retur.getWaktu()));
            ps.setString(9, retur.getAlasan());
            ps.setLong(10, retur.getTotalRefund());
            ps.setString(11, retur.getMetodeRefund().name());
            ps.setString(12, retur.getStatus().name());
            ps.setString(13, retur.getSyncStatus().name());
            ps.setString(14, retur.getIdempotencyKey());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                retur.setId(keys.getLong(1));
            }
        }
        for (DetailRetur d : retur.getDetails()) {
            String sqlDetail = "INSERT INTO detail_retur(retur_id,barang_id,kode_barang,nama_barang,qty,kondisi,harga_jual,harga_beli,refund) VALUES(?,?,?,?,?,?,?,?,?)";
            try (PreparedStatement ps = connection.prepareStatement(sqlDetail)) {
                ps.setLong(1, retur.getId());
                ps.setLong(2, d.getBarangId());
                ps.setString(3, d.getKodeBarang());
                ps.setString(4, d.getNamaBarang());
                ps.setInt(5, d.getQty());
                ps.setString(6, d.getKondisi().name());
                ps.setLong(7, d.getHargaJual());
                ps.setLong(8, d.getHargaBeli());
                ps.setLong(9, d.getRefund());
                ps.executeUpdate();
            }
        }
        return retur.getId();
    }

    public void updateApproval(Connection connection, Retur retur) throws SQLException {
        String sql = "UPDATE retur SET status=?, disetujui_oleh=?, total_refund=?, shift_id=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, retur.getStatus().name());
            ps.setString(2, retur.getDisetujuiOleh());
            ps.setLong(3, retur.getTotalRefund());
            if (retur.getShiftId() > 0) {
                ps.setLong(4, retur.getShiftId());
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.setLong(5, retur.getId());
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Retur sudah diproses.");
            }
        }
    }

    public Optional<Retur> findById(Connection connection, long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM retur WHERE id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Retur retur = map(rs);
                loadDetails(connection, retur);
                return Optional.of(retur);
            }
        }
    }

    public Optional<Retur> findByNomor(Connection connection, String nomor) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM retur WHERE nomor=?")) {
            ps.setString(1, nomor);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Retur retur = map(rs);
                loadDetails(connection, retur);
                return Optional.of(retur);
            }
        }
    }

    public List<Retur> listPending(Connection connection) throws SQLException {
        List<Retur> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM retur WHERE status='MENUNGGU' ORDER BY waktu");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Retur retur = map(rs);
                loadDetails(connection, retur);
                list.add(retur);
            }
        }
        return list;
    }

    public List<Retur> listRecent(Connection connection, int limit) throws SQLException {
        List<Retur> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM retur ORDER BY waktu DESC LIMIT ?")) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public List<Retur> listByTransaksi(Connection connection, long transaksiId) throws SQLException {
        List<Retur> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT * FROM retur WHERE transaksi_id=? AND status<>'DITOLAK' ORDER BY waktu")) {
            ps.setLong(1, transaksiId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public int totalReturnedQty(Connection connection, long transaksiId, long barangId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(d.qty),0) AS qty FROM detail_retur d JOIN retur r ON r.id=d.retur_id "
                + "WHERE r.transaksi_id=? AND d.barang_id=? AND r.status<>'DITOLAK'";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, transaksiId);
            ps.setLong(2, barangId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("qty") : 0;
            }
        }
    }

    public long sumRefund(Connection connection, java.time.LocalDateTime start, java.time.LocalDateTime end) throws SQLException {
        String sql = "SELECT COALESCE(SUM(total_refund),0) FROM retur WHERE status='DISETUJUI' AND waktu>=? AND waktu<=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, TimeUtil.formatIso(start));
            ps.setString(2, TimeUtil.formatIso(end));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        }
    }

    public void updateSyncStatus(Connection connection, long id, StatusSync status) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("UPDATE retur SET sync_status=? WHERE id=?")) {
            ps.setString(1, status.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void loadDetails(Connection connection, Retur retur) throws SQLException {
        retur.getDetails().clear();
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM detail_retur WHERE retur_id=? ORDER BY id")) {
            ps.setLong(1, retur.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetailRetur d = new DetailRetur();
                    d.setId(rs.getLong("id"));
                    d.setReturId(rs.getLong("retur_id"));
                    d.setBarangId(rs.getLong("barang_id"));
                    d.setKodeBarang(rs.getString("kode_barang"));
                    d.setNamaBarang(rs.getString("nama_barang"));
                    d.setQty(rs.getInt("qty"));
                    d.setKondisi(KondisiBarang.valueOf(rs.getString("kondisi")));
                    d.setHargaJual(rs.getLong("harga_jual"));
                    d.setHargaBeli(rs.getLong("harga_beli"));
                    d.setRefund(rs.getLong("refund"));
                    retur.getDetails().add(d);
                }
            }
        }
    }

    private Retur map(ResultSet rs) throws SQLException {
        Retur r = new Retur();
        r.setId(rs.getLong("id"));
        r.setNomor(rs.getString("nomor"));
        r.setTransaksiId(rs.getLong("transaksi_id"));
        r.setTrxNomor(rs.getString("trx_nomor"));
        r.setKasirId(rs.getLong("kasir_id"));
        r.setKasirNama(rs.getString("kasir_nama"));
        r.setShiftId(rs.getLong("shift_id"));
        r.setDisetujuiOleh(rs.getString("disetujui_oleh"));
        r.setWaktu(TimeUtil.parseIso(rs.getString("waktu")));
        r.setAlasan(rs.getString("alasan"));
        r.setTotalRefund(rs.getLong("total_refund"));
        r.setMetodeRefund(MetodePembayaran.valueOf(rs.getString("metode_refund")));
        r.setStatus(StatusRetur.valueOf(rs.getString("status")));
        r.setSyncStatus(StatusSync.valueOf(rs.getString("sync_status")));
        r.setIdempotencyKey(rs.getString("idempotency_key"));
        return r;
    }
}
