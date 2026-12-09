package id.sinarmart.core.repo;

import id.sinarmart.common.model.StatusPenerimaan;
import id.sinarmart.common.model.StatusPesanan;
import id.sinarmart.common.model.StatusReturPemasok;
import id.sinarmart.common.model.TipePembayaranPemasok;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.DetailPenerimaan;
import id.sinarmart.core.model.DetailPesanan;
import id.sinarmart.core.model.PembayaranPemasok;
import id.sinarmart.core.model.PenerimaanBarang;
import id.sinarmart.core.model.PesananPembelian;
import id.sinarmart.core.model.ReturPemasok;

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

public class ProcurementRepository {
    public long nextPesanan(Connection connection, LocalDate date) throws SQLException {
        return next(connection, "PO-" + TimeUtil.TOKEN_DATE.format(date));
    }

    public long nextPenerimaan(Connection connection, LocalDate date) throws SQLException {
        return next(connection, "RCV-" + TimeUtil.TOKEN_DATE.format(date));
    }

    public long nextReturPemasok(Connection connection, LocalDate date) throws SQLException {
        return next(connection, "RTP-" + TimeUtil.TOKEN_DATE.format(date));
    }

    private long next(Connection connection, String key) throws SQLException {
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

    public long insertPesanan(Connection connection, PesananPembelian pesanan) throws SQLException {
        String sql = "INSERT INTO pesanan_pembelian(nomor,pemasok_id,tanggal,status,total) VALUES(?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, pesanan.getNomor());
            ps.setLong(2, pesanan.getPemasokId());
            ps.setString(3, TimeUtil.formatIso(pesanan.getTanggal()));
            ps.setString(4, pesanan.getStatus().name());
            ps.setLong(5, pesanan.getTotal());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                pesanan.setId(keys.getLong(1));
            }
        }
        for (DetailPesanan d : pesanan.getDetails()) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO detail_pesanan(pesanan_id,barang_id,kode_barang,nama_barang,qty,harga_beli,subtotal) VALUES(?,?,?,?,?,?,?)")) {
                ps.setLong(1, pesanan.getId());
                ps.setLong(2, d.getBarangId());
                ps.setString(3, d.getKodeBarang());
                ps.setString(4, d.getNamaBarang());
                ps.setInt(5, d.getQty());
                ps.setLong(6, d.getHargaBeli());
                ps.setLong(7, d.getSubtotal());
                ps.executeUpdate();
            }
        }
        return pesanan.getId();
    }

    public List<PesananPembelian> listPesanan(Connection connection) throws SQLException {
        List<PesananPembelian> list = new ArrayList<>();
        String sql = "SELECT p.*, s.nama AS pemasok_nama FROM pesanan_pembelian p JOIN pemasok s ON s.id=p.pemasok_id ORDER BY p.id DESC";
        try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                PesananPembelian po = mapPesanan(rs);
                loadDetailPesanan(connection, po);
                list.add(po);
            }
        }
        return list;
    }

    public Optional<PesananPembelian> findPesanan(Connection connection, long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT p.*, s.nama AS pemasok_nama FROM pesanan_pembelian p JOIN pemasok s ON s.id=p.pemasok_id WHERE p.id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                PesananPembelian po = mapPesanan(rs);
                loadDetailPesanan(connection, po);
                return Optional.of(po);
            }
        }
    }

    public long insertPenerimaan(Connection connection, PenerimaanBarang pb) throws SQLException {
        String sql = "INSERT INTO penerimaan_barang(nomor,pesanan_id,pemasok_id,faktur,tanggal,status,catatan) VALUES(?,?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, pb.getNomor());
            if (pb.getPesananId() > 0) {
                ps.setLong(2, pb.getPesananId());
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            ps.setLong(3, pb.getPemasokId());
            ps.setString(4, pb.getFaktur());
            ps.setString(5, TimeUtil.formatIso(pb.getTanggal()));
            ps.setString(6, pb.getStatus().name());
            ps.setString(7, pb.getCatatan());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                pb.setId(keys.getLong(1));
            }
        }
        for (DetailPenerimaan d : pb.getDetails()) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO detail_penerimaan(penerimaan_id,barang_id,kode_barang,nama_barang,qty_faktur,qty_baik,qty_rusak,qty_diganti,harga_beli) VALUES(?,?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, pb.getId());
                ps.setLong(2, d.getBarangId());
                ps.setString(3, d.getKodeBarang());
                ps.setString(4, d.getNamaBarang());
                ps.setInt(5, d.getQtyFaktur());
                ps.setInt(6, d.getQtyBaik());
                ps.setInt(7, d.getQtyRusak());
                ps.setInt(8, d.getQtyDiganti());
                ps.setLong(9, d.getHargaBeli());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    d.setId(keys.getLong(1));
                }
            }
        }
        return pb.getId();
    }

    public List<PenerimaanBarang> listPenerimaan(Connection connection, String status) throws SQLException {
        List<PenerimaanBarang> list = new ArrayList<>();
        String sql = "SELECT r.*, s.nama AS pemasok_nama FROM penerimaan_barang r JOIN pemasok s ON s.id=r.pemasok_id "
                + (status == null ? "" : "WHERE r.status=? ") + "ORDER BY r.id DESC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (status != null) {
                ps.setString(1, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PenerimaanBarang pb = mapPenerimaan(rs);
                    loadDetailPenerimaan(connection, pb);
                    list.add(pb);
                }
            }
        }
        return list;
    }

    public Optional<PenerimaanBarang> findPenerimaan(Connection connection, long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT r.*, s.nama AS pemasok_nama FROM penerimaan_barang r JOIN pemasok s ON s.id=r.pemasok_id WHERE r.id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                PenerimaanBarang pb = mapPenerimaan(rs);
                loadDetailPenerimaan(connection, pb);
                return Optional.of(pb);
            }
        }
    }

    public void updatePenerimaanStatus(Connection connection, long id, StatusPenerimaan status, String oleh) throws SQLException {
        String sql = "UPDATE penerimaan_barang SET status=?, disetujui_oleh=?, waktu_approve=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, oleh);
            ps.setString(3, TimeUtil.formatIso(TimeUtil.now()));
            ps.setLong(4, id);
            ps.executeUpdate();
        }
    }

    public void updatePesananStatus(Connection connection, long id, StatusPesanan status) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("UPDATE pesanan_pembelian SET status=? WHERE id=?")) {
            ps.setString(1, status.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        }
    }

    public long insertPembayaran(Connection connection, PembayaranPemasok p) throws SQLException {
        String sql = "INSERT INTO pembayaran_pemasok(penerimaan_id,tipe,jumlah,jatuh_tempo,status,waktu) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.getPenerimaanId());
            ps.setString(2, p.getTipe().name());
            ps.setLong(3, p.getJumlah());
            ps.setString(4, p.getJatuhTempo() == null ? null : p.getJatuhTempo().toString());
            ps.setString(5, p.getStatus());
            ps.setString(6, TimeUtil.formatIso(p.getWaktu()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public long insertReturPemasok(Connection connection, ReturPemasok retur) throws SQLException {
        String sql = "INSERT INTO retur_pemasok(nomor,penerimaan_id,detail_penerimaan_id,pemasok_id,barang_id,"
                + "kode_barang,nama_barang,qty,harga_beli,status,alasan,waktu,catatan) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, retur.getNomor());
            ps.setLong(2, retur.getPenerimaanId());
            ps.setLong(3, retur.getDetailPenerimaanId());
            ps.setLong(4, retur.getPemasokId());
            ps.setLong(5, retur.getBarangId());
            ps.setString(6, retur.getKodeBarang());
            ps.setString(7, retur.getNamaBarang());
            ps.setInt(8, retur.getQty());
            ps.setLong(9, retur.getHargaBeli());
            ps.setString(10, retur.getStatus().name());
            ps.setString(11, retur.getAlasan());
            ps.setString(12, TimeUtil.formatIso(retur.getWaktu()));
            ps.setString(13, retur.getCatatan());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                retur.setId(keys.getLong(1));
            }
        }
        return retur.getId();
    }

    public List<ReturPemasok> listReturPemasok(Connection connection, String status) throws SQLException {
        List<ReturPemasok> list = new ArrayList<>();
        String sql = "SELECT r.*, p.nomor AS penerimaan_nomor, s.nama AS pemasok_nama "
                + "FROM retur_pemasok r JOIN penerimaan_barang p ON p.id=r.penerimaan_id "
                + "JOIN pemasok s ON s.id=r.pemasok_id "
                + (status == null ? "" : "WHERE r.status=? ") + "ORDER BY r.id DESC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (status != null) {
                ps.setString(1, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReturPemasok(rs));
                }
            }
        }
        return list;
    }

    public Optional<ReturPemasok> findReturPemasok(Connection connection, long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT r.*, p.nomor AS penerimaan_nomor, s.nama AS pemasok_nama "
                        + "FROM retur_pemasok r JOIN penerimaan_barang p ON p.id=r.penerimaan_id "
                        + "JOIN pemasok s ON s.id=r.pemasok_id WHERE r.id=?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapReturPemasok(rs)) : Optional.empty();
            }
        }
    }

    public void tandaiReturPemasokDiterima(Connection connection, long id, String oleh) throws SQLException {
        String sql = "UPDATE retur_pemasok SET status=?, diterima_oleh=?, waktu_diterima=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, StatusReturPemasok.DITERIMA.name());
            ps.setString(2, oleh);
            ps.setString(3, TimeUtil.formatIso(TimeUtil.now()));
            ps.setLong(4, id);
            ps.executeUpdate();
        }
    }

    public void tambahQtyDiganti(Connection connection, long detailPenerimaanId, int qty) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE detail_penerimaan SET qty_diganti=qty_diganti+? WHERE id=?")) {
            ps.setInt(1, qty);
            ps.setLong(2, detailPenerimaanId);
            ps.executeUpdate();
        }
    }

    private ReturPemasok mapReturPemasok(ResultSet rs) throws SQLException {
        ReturPemasok r = new ReturPemasok();
        r.setId(rs.getLong("id"));
        r.setNomor(rs.getString("nomor"));
        r.setPenerimaanId(rs.getLong("penerimaan_id"));
        r.setPenerimaanNomor(rs.getString("penerimaan_nomor"));
        r.setDetailPenerimaanId(rs.getLong("detail_penerimaan_id"));
        r.setPemasokId(rs.getLong("pemasok_id"));
        r.setPemasokNama(rs.getString("pemasok_nama"));
        r.setBarangId(rs.getLong("barang_id"));
        r.setKodeBarang(rs.getString("kode_barang"));
        r.setNamaBarang(rs.getString("nama_barang"));
        r.setQty(rs.getInt("qty"));
        r.setHargaBeli(rs.getLong("harga_beli"));
        r.setStatus(StatusReturPemasok.valueOf(rs.getString("status")));
        r.setAlasan(rs.getString("alasan"));
        r.setWaktu(TimeUtil.parseIso(rs.getString("waktu")));
        r.setDiterimaOleh(rs.getString("diterima_oleh"));
        r.setWaktuDiterima(TimeUtil.parseIso(rs.getString("waktu_diterima")));
        r.setCatatan(rs.getString("catatan"));
        return r;
    }

    private PesananPembelian mapPesanan(ResultSet rs) throws SQLException {
        PesananPembelian po = new PesananPembelian();
        po.setId(rs.getLong("id"));
        po.setNomor(rs.getString("nomor"));
        po.setPemasokId(rs.getLong("pemasok_id"));
        po.setPemasokNama(rs.getString("pemasok_nama"));
        po.setTanggal(TimeUtil.parseIso(rs.getString("tanggal")));
        po.setStatus(StatusPesanan.valueOf(rs.getString("status")));
        po.setTotal(rs.getLong("total"));
        return po;
    }

    private PenerimaanBarang mapPenerimaan(ResultSet rs) throws SQLException {
        PenerimaanBarang pb = new PenerimaanBarang();
        pb.setId(rs.getLong("id"));
        pb.setNomor(rs.getString("nomor"));
        pb.setPesananId(rs.getLong("pesanan_id"));
        pb.setPemasokId(rs.getLong("pemasok_id"));
        pb.setPemasokNama(rs.getString("pemasok_nama"));
        pb.setFaktur(rs.getString("faktur"));
        pb.setTanggal(TimeUtil.parseIso(rs.getString("tanggal")));
        pb.setStatus(StatusPenerimaan.valueOf(rs.getString("status")));
        pb.setDisetujuiOleh(rs.getString("disetujui_oleh"));
        pb.setWaktuApprove(TimeUtil.parseIso(rs.getString("waktu_approve")));
        pb.setCatatan(rs.getString("catatan"));
        return pb;
    }

    private void loadDetailPesanan(Connection connection, PesananPembelian po) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM detail_pesanan WHERE pesanan_id=?")) {
            ps.setLong(1, po.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetailPesanan d = new DetailPesanan();
                    d.setId(rs.getLong("id"));
                    d.setPesananId(rs.getLong("pesanan_id"));
                    d.setBarangId(rs.getLong("barang_id"));
                    d.setKodeBarang(rs.getString("kode_barang"));
                    d.setNamaBarang(rs.getString("nama_barang"));
                    d.setQty(rs.getInt("qty"));
                    d.setHargaBeli(rs.getLong("harga_beli"));
                    d.setSubtotal(rs.getLong("subtotal"));
                    po.getDetails().add(d);
                }
            }
        }
    }

    private void loadDetailPenerimaan(Connection connection, PenerimaanBarang pb) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM detail_penerimaan WHERE penerimaan_id=?")) {
            ps.setLong(1, pb.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DetailPenerimaan d = new DetailPenerimaan();
                    d.setId(rs.getLong("id"));
                    d.setPenerimaanId(rs.getLong("penerimaan_id"));
                    d.setBarangId(rs.getLong("barang_id"));
                    d.setKodeBarang(rs.getString("kode_barang"));
                    d.setNamaBarang(rs.getString("nama_barang"));
                    d.setQtyFaktur(rs.getInt("qty_faktur"));
                    d.setQtyBaik(rs.getInt("qty_baik"));
                    d.setQtyRusak(rs.getInt("qty_rusak"));
                    d.setQtyDiganti(rs.getInt("qty_diganti"));
                    d.setHargaBeli(rs.getLong("harga_beli"));
                    pb.getDetails().add(d);
                }
            }
        }
    }
}
