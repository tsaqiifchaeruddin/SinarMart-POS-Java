package id.sinarmart.core.repo;

import id.sinarmart.common.model.MetodePembayaran;
import id.sinarmart.common.model.StatusPembayaran;
import id.sinarmart.common.model.StatusSync;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.DetailTransaksi;
import id.sinarmart.core.model.NonTunai;
import id.sinarmart.core.model.Pembayaran;
import id.sinarmart.core.model.Tunai;
import id.sinarmart.core.model.Transaksi;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TransaksiRepository {
    public long nextSequence(Connection connection, LocalDate date) throws SQLException {
        String key = TimeUtil.TOKEN_DATE.format(date);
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

    public long insert(Connection connection, Transaksi t) throws SQLException {
        String sql = "INSERT INTO transaksi(nomor,shift_id,kasir_id,waktu,subtotal,diskon_otomatis,diskon_manual,diskon_manual_oleh,diskon_manual_alasan,pajak_persen,pajak_nominal,total,status_bayar,sync_status,idempotency_key,created_at) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getNomor());
            ps.setLong(2, t.getShiftId());
            ps.setLong(3, t.getKasirId());
            ps.setString(4, TimeUtil.formatIso(t.getWaktu()));
            ps.setLong(5, t.getSubtotal());
            ps.setLong(6, t.getDiskonOtomatis());
            ps.setLong(7, t.getDiskonManual());
            if (t.getDiskonManualOleh() == null) {
                ps.setNull(8, Types.VARCHAR);
            } else {
                ps.setString(8, t.getDiskonManualOleh());
            }
            ps.setString(9, t.getDiskonManualAlasan());
            ps.setDouble(10, t.getPajakPersen());
            ps.setLong(11, t.getPajakNominal());
            ps.setLong(12, t.getTotal());
            ps.setString(13, t.getStatusBayar().name());
            ps.setString(14, t.getSyncStatus().name());
            ps.setString(15, t.getIdempotencyKey());
            ps.setString(16, TimeUtil.formatIso(t.getWaktu()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                t.setId(keys.getLong(1));
            }
        }
        for (DetailTransaksi d : t.getDetails()) {
            insertDetail(connection, t.getId(), d);
        }
        if (t.getPembayaran() != null) {
            insertPembayaran(connection, t.getId(), t.getPembayaran(), t.getTotal());
        }
        return t.getId();
    }

    private void insertDetail(Connection connection, long transaksiId, DetailTransaksi d) throws SQLException {
        String sql = "INSERT INTO detail_transaksi(transaksi_id,barang_id,kode_barang,nama_barang,qty,harga_jual,harga_beli,subtotal) VALUES(?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, transaksiId);
            ps.setLong(2, d.getBarangId());
            ps.setString(3, d.getKodeBarang());
            ps.setString(4, d.getNamaBarang());
            ps.setInt(5, d.getQty());
            ps.setLong(6, d.getHargaJual());
            ps.setLong(7, d.getHargaBeli());
            ps.setLong(8, d.getSubtotal());
            ps.executeUpdate();
        }
    }

    private void insertPembayaran(Connection connection, long transaksiId, Pembayaran p, long total) throws SQLException {
        String sql = "INSERT INTO pembayaran(transaksi_id,metode,nominal,total,uang_diterima,kembalian,referensi,status,waktu) VALUES(?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, transaksiId);
            ps.setString(2, p.getMetode().name());
            ps.setLong(3, p.getNominal());
            ps.setLong(4, total);
            ps.setLong(5, p.getUangDiterima());
            ps.setLong(6, p.getKembalian());
            ps.setString(7, p.getReferensi());
            ps.setString(8, p.getStatus().name());
            ps.setString(9, TimeUtil.formatIso(p.getWaktu() == null ? TimeUtil.now() : p.getWaktu()));
            ps.executeUpdate();
        }
    }

    public Optional<Transaksi> findByNomor(Connection connection, String nomor) throws SQLException {
        String sql = "SELECT t.*, p.nama AS kasir_nama FROM transaksi t JOIN pengguna p ON p.id=t.kasir_id WHERE t.nomor=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, nomor);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Transaksi t = map(rs);
                loadDetails(connection, t);
                loadPembayaran(connection, t);
                return Optional.of(t);
            }
        }
    }

    public Optional<Transaksi> findById(Connection connection, long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT t.*, p.nama AS kasir_nama FROM transaksi t JOIN pengguna p ON p.id=t.kasir_id WHERE t.id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Transaksi t = map(rs);
                loadDetails(connection, t);
                loadPembayaran(connection, t);
                return Optional.of(t);
            }
        }
    }

    public List<Transaksi> listRecent(Connection connection, int limit) throws SQLException {
        List<Transaksi> list = new ArrayList<>();
        String sql = "SELECT t.*, p.nama AS kasir_nama FROM transaksi t JOIN pengguna p ON p.id=t.kasir_id ORDER BY t.waktu DESC LIMIT ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public List<Transaksi> listByShift(Connection connection, long shiftId) throws SQLException {
        List<Transaksi> list = new ArrayList<>();
        String sql = "SELECT t.*, p.nama AS kasir_nama FROM transaksi t JOIN pengguna p ON p.id=t.kasir_id WHERE t.shift_id=? ORDER BY t.waktu";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, shiftId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public List<Transaksi> listBetween(Connection connection, LocalDateTime start, LocalDateTime end) throws SQLException {
        List<Transaksi> list = new ArrayList<>();
        String sql = "SELECT t.*, p.nama AS kasir_nama FROM transaksi t JOIN pengguna p ON p.id=t.kasir_id WHERE t.waktu >= ? AND t.waktu <= ? ORDER BY t.waktu";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, TimeUtil.formatIso(start));
            ps.setString(2, TimeUtil.formatIso(end));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public void updateSyncStatus(Connection connection, long id, StatusSync status) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("UPDATE transaksi SET sync_status=? WHERE id=?")) {
            ps.setString(1, status.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public void loadDetails(Connection connection, Transaksi t) throws SQLException {
        t.getDetails().clear();
        String sql = "SELECT * FROM detail_transaksi WHERE transaksi_id=? ORDER BY id";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, t.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetailTransaksi d = new DetailTransaksi();
                    d.setId(rs.getLong("id"));
                    d.setTransaksiId(rs.getLong("transaksi_id"));
                    d.setBarangId(rs.getLong("barang_id"));
                    d.setKodeBarang(rs.getString("kode_barang"));
                    d.setNamaBarang(rs.getString("nama_barang"));
                    d.setQty(rs.getInt("qty"));
                    d.setHargaJual(rs.getLong("harga_jual"));
                    d.setHargaBeli(rs.getLong("harga_beli"));
                    d.setSubtotal(rs.getLong("subtotal"));
                    t.getDetails().add(d);
                }
            }
        }
    }

    public void loadPembayaran(Connection connection, Transaksi t) throws SQLException {
        String sql = "SELECT * FROM pembayaran WHERE transaksi_id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, t.getId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return;
                }
                MetodePembayaran metode = MetodePembayaran.valueOf(rs.getString("metode"));
                Pembayaran p;
                if (metode == MetodePembayaran.TUNAI) {
                    Tunai tunai = new Tunai(rs.getLong("uang_diterima"));
                    p = tunai;
                } else {
                    NonTunai nonTunai = new NonTunai(metode);
                    nonTunai.setNominal(rs.getLong("nominal"));
                    nonTunai.setReferensi(rs.getString("referensi"));
                    p = nonTunai;
                }
                p.setId(rs.getLong("id"));
                p.setTransaksiId(rs.getLong("transaksi_id"));
                p.setNominal(rs.getLong("nominal"));
                p.setTotal(rs.getLong("total"));
                p.setStatus(StatusPembayaran.valueOf(rs.getString("status")));
                p.setWaktu(TimeUtil.parseIso(rs.getString("waktu")));
                t.setPembayaran(p);
            }
        }
    }

    public SalesSummary summary(Connection connection, LocalDateTime start, LocalDateTime end) throws SQLException {
        SalesSummary s = new SalesSummary();
        String sql = "SELECT COUNT(*) AS jumlah, COALESCE(SUM(t.subtotal),0) AS subtotal, "
                + "COALESCE(SUM(t.diskon_otomatis),0) AS diskon_otomatis, COALESCE(SUM(t.diskon_manual),0) AS diskon_manual, "
                + "COALESCE(SUM(t.pajak_nominal),0) AS pajak, COALESCE(SUM(t.total),0) AS total, "
                + "COALESCE(SUM(CASE WHEN p.metode='TUNAI' THEN p.total ELSE 0 END),0) AS tunai, "
                + "COALESCE(SUM(CASE WHEN p.metode<>'TUNAI' THEN p.total ELSE 0 END),0) AS nontunai "
                + "FROM transaksi t LEFT JOIN pembayaran p ON p.transaksi_id=t.id "
                + "WHERE t.status_bayar='LUNAS' AND t.waktu>=? AND t.waktu<=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, TimeUtil.formatIso(start));
            ps.setString(2, TimeUtil.formatIso(end));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    s.jumlahTransaksi = rs.getInt("jumlah");
                    s.subtotal = rs.getLong("subtotal");
                    s.diskonOtomatis = rs.getLong("diskon_otomatis");
                    s.diskonManual = rs.getLong("diskon_manual");
                    s.pajak = rs.getLong("pajak");
                    s.total = rs.getLong("total");
                    s.tunai = rs.getLong("tunai");
                    s.nonTunai = rs.getLong("nontunai");
                }
            }
        }
        String cogsSql = "SELECT COALESCE(SUM(d.harga_beli*d.qty),0) AS cogs, COALESCE(SUM(d.subtotal),0) AS penjualan_kotor "
                + "FROM detail_transaksi d JOIN transaksi t ON t.id=d.transaksi_id "
                + "WHERE t.status_bayar='LUNAS' AND t.waktu>=? AND t.waktu<=?";
        try (PreparedStatement ps = connection.prepareStatement(cogsSql)) {
            ps.setString(1, TimeUtil.formatIso(start));
            ps.setString(2, TimeUtil.formatIso(end));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    s.cogs = rs.getLong("cogs");
                }
            }
        }
        s.labaKotor = s.total - s.cogs;
        return s;
    }

    public List<ProductSales> topProducts(Connection connection, LocalDateTime start, LocalDateTime end, int limit) throws SQLException {
        List<ProductSales> list = new ArrayList<>();
        String sql = "SELECT d.kode_barang, d.nama_barang, SUM(d.qty) AS qty, SUM(d.subtotal) AS total "
                + "FROM detail_transaksi d JOIN transaksi t ON t.id=d.transaksi_id "
                + "WHERE t.status_bayar='LUNAS' AND t.waktu>=? AND t.waktu<=? "
                + "GROUP BY d.kode_barang, d.nama_barang ORDER BY qty DESC LIMIT ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, TimeUtil.formatIso(start));
            ps.setString(2, TimeUtil.formatIso(end));
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ProductSales(rs.getString("kode_barang"), rs.getString("nama_barang"),
                            rs.getInt("qty"), rs.getLong("total")));
                }
            }
        }
        return list;
    }

    private Transaksi map(ResultSet rs) throws SQLException {
        Transaksi t = new Transaksi();
        t.setId(rs.getLong("id"));
        t.setNomor(rs.getString("nomor"));
        t.setShiftId(rs.getLong("shift_id"));
        t.setKasirId(rs.getLong("kasir_id"));
        t.setKasirNama(rs.getString("kasir_nama"));
        t.setWaktu(TimeUtil.parseIso(rs.getString("waktu")));
        t.setSubtotal(rs.getLong("subtotal"));
        t.setDiskonOtomatis(rs.getLong("diskon_otomatis"));
        t.setDiskonManual(rs.getLong("diskon_manual"));
        t.setDiskonManualOleh(rs.getString("diskon_manual_oleh"));
        t.setDiskonManualAlasan(rs.getString("diskon_manual_alasan"));
        t.setPajakPersen(rs.getDouble("pajak_persen"));
        t.setPajakNominal(rs.getLong("pajak_nominal"));
        t.setTotal(rs.getLong("total"));
        t.setStatusBayar(StatusPembayaran.valueOf(rs.getString("status_bayar")));
        t.setSyncStatus(StatusSync.valueOf(rs.getString("sync_status")));
        t.setIdempotencyKey(rs.getString("idempotency_key"));
        return t;
    }

    public static class SalesSummary {
        public int jumlahTransaksi;
        public long subtotal;
        public long diskonOtomatis;
        public long diskonManual;
        public long pajak;
        public long total;
        public long tunai;
        public long nonTunai;
        public long cogs;
        public long labaKotor;
    }

    public record ProductSales(String kode, String nama, long qty, long total) {
    }
}
