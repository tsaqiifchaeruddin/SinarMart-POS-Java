package id.sinarmart.core.repo;

import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.Kategori;
import id.sinarmart.core.model.Pemasok;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BarangRepository {
    public List<Barang> findAll(Connection connection, boolean hanyaAktif) throws SQLException {
        String sql = "SELECT b.*, k.nama AS kategori_nama FROM barang b LEFT JOIN kategori k ON k.id = b.kategori_id "
                + (hanyaAktif ? "WHERE b.aktif = 1 " : "") + "ORDER BY b.nama";
        List<Barang> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public List<Barang> search(Connection connection, String keyword, boolean hanyaAktif) throws SQLException {
        String sql = "SELECT b.*, k.nama AS kategori_nama FROM barang b LEFT JOIN kategori k ON k.id = b.kategori_id "
                + "WHERE (lower(b.nama) LIKE ? OR lower(b.kode) LIKE ? OR lower(COALESCE(b.barcode,'')) LIKE ?) "
                + (hanyaAktif ? "AND b.aktif = 1 " : "") + "ORDER BY b.nama LIMIT 100";
        List<Barang> list = new ArrayList<>();
        String pattern = "%" + (keyword == null ? "" : keyword.toLowerCase()) + "%";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public Optional<Barang> findById(Connection connection, long id) throws SQLException {
        return findOne(connection, "SELECT b.*, k.nama AS kategori_nama FROM barang b LEFT JOIN kategori k ON k.id=b.kategori_id WHERE b.id = ?", id);
    }

    public Optional<Barang> findByKode(Connection connection, String kode) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT b.*, k.nama AS kategori_nama FROM barang b LEFT JOIN kategori k ON k.id=b.kategori_id WHERE lower(b.kode)=lower(?)")) {
            ps.setString(1, kode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public Optional<Barang> findByBarcode(Connection connection, String barcode) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT b.*, k.nama AS kategori_nama FROM barang b LEFT JOIN kategori k ON k.id=b.kategori_id WHERE b.barcode=? LIMIT 1")) {
            ps.setString(1, barcode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public boolean existsBarcode(Connection connection, String barcode, long kecualiId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT 1 FROM barang WHERE barcode=? AND id<>? LIMIT 1")) {
            ps.setString(1, barcode);
            ps.setLong(2, kecualiId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<Barang> findLowStock(Connection connection) throws SQLException {
        List<Barang> list = new ArrayList<>();
        String sql = "SELECT b.*, k.nama AS kategori_nama FROM barang b LEFT JOIN kategori k ON k.id=b.kategori_id "
                + "WHERE b.aktif=1 AND b.stok < b.stok_minimum ORDER BY (b.stok_minimum - b.stok) DESC, b.nama";
        try (PreparedStatement ps = connection.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public long insert(Connection connection, Barang barang) throws SQLException {
        String sql = "INSERT INTO barang(kode,barcode,nama,kategori_id,satuan,harga_beli,harga_jual,stok,stok_minimum,aktif,created_at,updated_at) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, barang);
            ps.setString(11, TimeUtil.formatIso(TimeUtil.now()));
            ps.setString(12, TimeUtil.formatIso(TimeUtil.now()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public void update(Connection connection, Barang barang) throws SQLException {
        String sql = "UPDATE barang SET kode=?,barcode=?,nama=?,kategori_id=?,satuan=?,harga_beli=?,harga_jual=?,stok=?,stok_minimum=?,aktif=?,updated_at=? WHERE id=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, barang);
            ps.setString(11, TimeUtil.formatIso(TimeUtil.now()));
            ps.setLong(12, barang.getId());
            ps.executeUpdate();
        }
    }

    private void bind(PreparedStatement ps, Barang b) throws SQLException {
        ps.setString(1, b.getKode());
        if (b.getBarcode() == null || b.getBarcode().isBlank()) {
            ps.setNull(2, Types.VARCHAR);
        } else {
            ps.setString(2, b.getBarcode());
        }
        ps.setString(3, b.getNama());
        if (b.getKategoriId() > 0) {
            ps.setLong(4, b.getKategoriId());
        } else {
            ps.setNull(4, Types.INTEGER);
        }
        ps.setString(5, b.getSatuan());
        ps.setLong(6, b.getHargaBeli());
        ps.setLong(7, b.getHargaJual());
        ps.setInt(8, b.getStok());
        ps.setInt(9, b.getStokMinimum());
        ps.setInt(10, b.isAktif() ? 1 : 0);
    }

    public void updateStok(Connection connection, long barangId, int stokBaru) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("UPDATE barang SET stok=?, updated_at=? WHERE id=?")) {
            ps.setInt(1, stokBaru);
            ps.setString(2, TimeUtil.formatIso(TimeUtil.now()));
            ps.setLong(3, barangId);
            ps.executeUpdate();
        }
    }

    public void logHarga(Connection connection, long barangId, long beliLama, long beliBaru,
                         long jualLama, long jualBaru, String oleh, String alasan) throws SQLException {
        String sql = "INSERT INTO harga_log(barang_id,harga_beli_lama,harga_beli_baru,harga_jual_lama,harga_jual_baru,diubah_oleh,alasan,waktu) VALUES(?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, barangId);
            ps.setLong(2, beliLama);
            ps.setLong(3, beliBaru);
            ps.setLong(4, jualLama);
            ps.setLong(5, jualBaru);
            ps.setString(6, oleh);
            ps.setString(7, alasan);
            ps.setString(8, TimeUtil.formatIso(TimeUtil.now()));
            ps.executeUpdate();
        }
    }

    public void logPenyesuaian(Connection connection, long barangId, int stokLama, int stokBaru, String alasan, String oleh) throws SQLException {
        String sql = "INSERT INTO penyesuaian_stok(barang_id,stok_lama,stok_baru,alasan,oleh,waktu) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, barangId);
            ps.setInt(2, stokLama);
            ps.setInt(3, stokBaru);
            ps.setString(4, alasan);
            ps.setString(5, oleh);
            ps.setString(6, TimeUtil.formatIso(TimeUtil.now()));
            ps.executeUpdate();
        }
    }

    public List<Kategori> findKategori(Connection connection) throws SQLException {
        List<Kategori> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT id,nama FROM kategori ORDER BY nama");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Kategori(rs.getLong("id"), rs.getString("nama")));
            }
        }
        return list;
    }

    public long insertKategori(Connection connection, String nama) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("INSERT INTO kategori(nama) VALUES(?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nama);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    public List<Pemasok> findPemasok(Connection connection) throws SQLException {
        List<Pemasok> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM pemasok ORDER BY nama");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Pemasok p = new Pemasok();
                p.setId(rs.getLong("id"));
                p.setKode(rs.getString("kode"));
                p.setNama(rs.getString("nama"));
                p.setKontak(rs.getString("kontak"));
                p.setAlamat(rs.getString("alamat"));
                p.setAktif(rs.getInt("aktif") == 1);
                list.add(p);
            }
        }
        return list;
    }

    public long insertPemasok(Connection connection, Pemasok p) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO pemasok(kode,nama,kontak,alamat,aktif) VALUES(?,?,?,?,1)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getKode());
            ps.setString(2, p.getNama());
            ps.setString(3, p.getKontak());
            ps.setString(4, p.getAlamat());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private Optional<Barang> findOne(Connection connection, String sql, long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    private Barang map(ResultSet rs) throws SQLException {
        Barang b = new Barang();
        b.setId(rs.getLong("id"));
        b.setKode(rs.getString("kode"));
        b.setBarcode(rs.getString("barcode"));
        b.setNama(rs.getString("nama"));
        b.setKategoriId(rs.getLong("kategori_id"));
        b.setKategoriNama(rs.getString("kategori_nama"));
        b.setSatuan(rs.getString("satuan"));
        b.setHargaBeli(rs.getLong("harga_beli"));
        b.setHargaJual(rs.getLong("harga_jual"));
        b.setStok(rs.getInt("stok"));
        b.setStokMinimum(rs.getInt("stok_minimum"));
        b.setAktif(rs.getInt("aktif") == 1);
        return b;
    }
}
