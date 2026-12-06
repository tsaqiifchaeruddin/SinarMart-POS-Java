package id.sinarmart.core.repo;

import id.sinarmart.common.model.StatusShift;
import id.sinarmart.common.model.TipeMutasiKas;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.MutasiKas;
import id.sinarmart.core.model.Shift;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ShiftRepository {
    public Optional<Shift> findOpen(Connection connection, long kasirId) throws SQLException {
        String sql = "SELECT s.*, p.nama AS kasir_nama FROM shift s JOIN pengguna p ON p.id=s.kasir_id "
                + "WHERE s.kasir_id=? AND s.status='BUKA'";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, kasirId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Shift> findById(Connection connection, long id) throws SQLException {
        String sql = "SELECT s.*, p.nama AS kasir_nama FROM shift s JOIN pengguna p ON p.id=s.kasir_id WHERE s.id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public long insert(Connection connection, Shift shift) throws SQLException {
        String sql = "INSERT INTO shift(kasir_id,waktu_buka,modal_awal,total_tunai,total_nontunai,total_refund_tunai,total_ambil_kas,total_setor_kas,jumlah_transaksi,uang_fisik,selisih,status,catatan) "
                + "VALUES(?,?,?,0,0,0,0,0,0,0,0,'BUKA',NULL)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, shift.getKasirId());
            ps.setString(2, TimeUtil.formatIso(shift.getWaktuBuka()));
            ps.setLong(3, shift.getModalAwal());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public void updateTotals(Connection connection, Shift shift) throws SQLException {
        String sql = "UPDATE shift SET total_tunai=?, total_nontunai=?, total_refund_tunai=?, total_ambil_kas=?, total_setor_kas=?, jumlah_transaksi=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, shift.getTotalTunai());
            ps.setLong(2, shift.getTotalNonTunai());
            ps.setLong(3, shift.getTotalRefundTunai());
            ps.setLong(4, shift.getTotalAmbilKas());
            ps.setLong(5, shift.getTotalSetorKas());
            ps.setInt(6, shift.getJumlahTransaksi());
            ps.setLong(7, shift.getId());
            ps.executeUpdate();
        }
    }

    public void close(Connection connection, Shift shift) throws SQLException {
        String sql = "UPDATE shift SET waktu_tutup=?, total_tunai=?, total_nontunai=?, total_refund_tunai=?, total_ambil_kas=?, total_setor_kas=?, jumlah_transaksi=?, uang_fisik=?, selisih=?, status='TUTUP', catatan=? WHERE id=? AND status='BUKA'";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, TimeUtil.formatIso(shift.getWaktuTutup()));
            ps.setLong(2, shift.getTotalTunai());
            ps.setLong(3, shift.getTotalNonTunai());
            ps.setLong(4, shift.getTotalRefundTunai());
            ps.setLong(5, shift.getTotalAmbilKas());
            ps.setLong(6, shift.getTotalSetorKas());
            ps.setInt(7, shift.getJumlahTransaksi());
            ps.setLong(8, shift.getUangFisik());
            ps.setLong(9, shift.getSelisih());
            ps.setString(10, shift.getCatatan());
            ps.setLong(11, shift.getId());
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Shift sudah ditutup.");
            }
        }
    }

    public ShiftTotals totals(Connection connection, long shiftId) throws SQLException {
        ShiftTotals t = new ShiftTotals();
        String sql = "SELECT COALESCE(SUM(CASE WHEN p.metode='TUNAI' THEN p.total ELSE 0 END),0) AS tunai, "
                + "COALESCE(SUM(CASE WHEN p.metode<>'TUNAI' THEN p.total ELSE 0 END),0) AS nontunai, "
                + "COUNT(*) AS jumlah FROM transaksi t JOIN pembayaran p ON p.transaksi_id=t.id "
                + "WHERE t.shift_id=? AND t.status_bayar='LUNAS'";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, shiftId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    t.tunai = rs.getLong("tunai");
                    t.nonTunai = rs.getLong("nontunai");
                    t.jumlahTransaksi = rs.getInt("jumlah");
                }
            }
        }
        String refundSql = "SELECT COALESCE(SUM(total_refund),0) AS refund FROM retur WHERE shift_id=? AND status='DISETUJUI' AND metode_refund='TUNAI'";
        try (PreparedStatement ps = connection.prepareStatement(refundSql)) {
            ps.setLong(1, shiftId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    t.refundTunai = rs.getLong("refund");
                }
            }
        }
        String mutasiSql = "SELECT tipe, COALESCE(SUM(jumlah),0) AS total FROM mutasi_kas WHERE shift_id=? GROUP BY tipe";
        try (PreparedStatement ps = connection.prepareStatement(mutasiSql)) {
            ps.setLong(1, shiftId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String tipe = rs.getString("tipe");
                    if ("AMBIL".equals(tipe)) {
                        t.ambilKas = rs.getLong("total");
                    } else if ("SETOR".equals(tipe)) {
                        t.setorKas = rs.getLong("total");
                    }
                }
            }
        }
        return t;
    }

    public long insertMutasi(Connection connection, MutasiKas mutasi) throws SQLException {
        String sql = "INSERT INTO mutasi_kas(shift_id,tipe,jumlah,alasan,disetujui_oleh,waktu) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, mutasi.getShiftId());
            ps.setString(2, mutasi.getTipe().name());
            ps.setLong(3, mutasi.getJumlah());
            ps.setString(4, mutasi.getAlasan());
            ps.setString(5, mutasi.getDisetujuiOleh());
            ps.setString(6, TimeUtil.formatIso(mutasi.getWaktu()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public List<MutasiKas> findMutasi(Connection connection, long shiftId) throws SQLException {
        List<MutasiKas> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM mutasi_kas WHERE shift_id=? ORDER BY waktu")) {
            ps.setLong(1, shiftId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MutasiKas m = new MutasiKas();
                    m.setId(rs.getLong("id"));
                    m.setShiftId(rs.getLong("shift_id"));
                    m.setTipe(TipeMutasiKas.valueOf(rs.getString("tipe")));
                    m.setJumlah(rs.getLong("jumlah"));
                    m.setAlasan(rs.getString("alasan"));
                    m.setDisetujuiOleh(rs.getString("disetujui_oleh"));
                    m.setWaktu(TimeUtil.parseIso(rs.getString("waktu")));
                    list.add(m);
                }
            }
        }
        return list;
    }

    public List<Shift> findByDate(Connection connection, LocalDateTime start, LocalDateTime end) throws SQLException {
        List<Shift> list = new ArrayList<>();
        String sql = "SELECT s.*, p.nama AS kasir_nama FROM shift s JOIN pengguna p ON p.id=s.kasir_id "
                + "WHERE s.waktu_buka >= ? AND s.waktu_buka <= ? ORDER BY s.waktu_buka DESC";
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

    private Shift map(ResultSet rs) throws SQLException {
        Shift s = new Shift();
        s.setId(rs.getLong("id"));
        s.setKasirId(rs.getLong("kasir_id"));
        s.setKasirNama(rs.getString("kasir_nama"));
        s.setWaktuBuka(TimeUtil.parseIso(rs.getString("waktu_buka")));
        s.setWaktuTutup(TimeUtil.parseIso(rs.getString("waktu_tutup")));
        s.setModalAwal(rs.getLong("modal_awal"));
        s.setTotalTunai(rs.getLong("total_tunai"));
        s.setTotalNonTunai(rs.getLong("total_nontunai"));
        s.setTotalRefundTunai(rs.getLong("total_refund_tunai"));
        s.setTotalAmbilKas(rs.getLong("total_ambil_kas"));
        s.setTotalSetorKas(rs.getLong("total_setor_kas"));
        s.setJumlahTransaksi(rs.getInt("jumlah_transaksi"));
        s.setUangFisik(rs.getLong("uang_fisik"));
        s.setSelisih(rs.getLong("selisih"));
        s.setStatus(StatusShift.valueOf(rs.getString("status")));
        s.setCatatan(rs.getString("catatan"));
        return s;
    }

    public static class ShiftTotals {
        public long tunai;
        public long nonTunai;
        public long refundTunai;
        public long ambilKas;
        public long setorKas;
        public int jumlahTransaksi;
    }
}
