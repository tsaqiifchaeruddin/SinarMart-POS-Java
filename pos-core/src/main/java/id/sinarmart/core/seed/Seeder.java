package id.sinarmart.core.seed;

import id.sinarmart.common.model.Role;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.Pemasok;
import id.sinarmart.core.repo.BarangRepository;
import id.sinarmart.core.repo.SettingsRepository;
import id.sinarmart.core.repo.UserRepository;
import id.sinarmart.core.util.PasswordHasher;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.Map;

/**
 * Data awal toko. Seed hanya dijalankan bila tabel masih kosong agar data pengguna
 * dan riwayat transaksi tidak tertimpa.
 */
public class Seeder {
    private final Database db;
    private final UserRepository userRepo;
    private final BarangRepository barangRepo;
    private final SettingsRepository settingsRepo;

    public Seeder(Database db, UserRepository userRepo, BarangRepository barangRepo, SettingsRepository settingsRepo) {
        this.db = db;
        this.userRepo = userRepo;
        this.barangRepo = barangRepo;
        this.settingsRepo = settingsRepo;
    }

    public void seedIfEmpty() {
        db.inTransaction(connection -> {
            seedPengguna(connection);
            seedKategoriDanPemasok(connection);
            seedBarang(connection);
            seedPengaturan(connection);
            return null;
        });
    }

    private void seedPengguna(Connection connection) throws Exception {
        if (count(connection, "pengguna") > 0) {
            return;
        }
        userRepo.insert(connection, "pemilik", PasswordHasher.hash("owner123"), "H. Ahmad Suryana", Role.PEMILIK);
        userRepo.insert(connection, "kasir1", PasswordHasher.hash("kasir123"), "Siti Rahmawati", Role.KASIR);
        userRepo.insert(connection, "gudang1", PasswordHasher.hash("gudang123"), "Budi Santoso", Role.ADMIN_GUDANG);
    }

    private void seedKategoriDanPemasok(Connection connection) throws Exception {
        if (count(connection, "kategori") == 0) {
            for (String nama : List.of("Sembako", "Minuman", "Makanan Ringan", "Perawatan Diri", "Rumah Tangga")) {
                barangRepo.insertKategori(connection, nama);
            }
        }
        if (count(connection, "pemasok") == 0) {
            barangRepo.insertPemasok(connection, new Pemasok("SUP-01", "CV Sumber Berkah",
                    "021-5550101", "Jl. Raya Pondok Aren No. 12, Tangerang Selatan"));
            barangRepo.insertPemasok(connection, new Pemasok("SUP-02", "PT Minuman Segar Nusantara",
                    "021-5550202", "Jl. Industri Raya No. 8, Tangerang"));
            barangRepo.insertPemasok(connection, new Pemasok("SUP-03", "UD Aneka Kebutuhan Rumah",
                    "021-5550303", "Jl. Melati Raya No. 90, Tangerang Selatan"));
        }
    }

    private void seedBarang(Connection connection) throws Exception {
        if (count(connection, "barang") > 0) {
            return;
        }
        long sembako = kategoriId(connection, "Sembako");
        long minuman = kategoriId(connection, "Minuman");
        long makanan = kategoriId(connection, "Makanan Ringan");
        long perawatan = kategoriId(connection, "Perawatan Diri");
        long rumah = kategoriId(connection, "Rumah Tangga");

        simpan(connection, "BRG-001", "Beras Premium 5 kg", sembako, "karung", 60_000, 68_000, 40, 10, true);
        simpan(connection, "BRG-002", "Minyak Goreng 2 L", sembako, "botol", 15_500, 18_000, 10, 12, true);
        simpan(connection, "BRG-003", "Teh Celup isi 3", minuman, "pak", 3_500, 5_000, 35, 10, true);
        simpan(connection, "BRG-004", "Gula Pasir 1 kg", sembako, "kg", 12_500, 15_000, 30, 8, true);
        simpan(connection, "BRG-005", "Telur Ayam 1 kg", sembako, "kg", 25_000, 28_000, 22, 6, true);
        simpan(connection, "BRG-006", "Mie Instan Goreng", makanan, "bungkus", 2_800, 3_500, 80, 20, true);
        simpan(connection, "BRG-007", "Air Mineral 600 ml", minuman, "botol", 2_500, 4_000, 60, 15, true);
        simpan(connection, "BRG-008", "Kopi Sachet", minuman, "sachet", 1_300, 2_000, 100, 25, true);
        simpan(connection, "BRG-009", "Sabun Mandi Batang", perawatan, "buah", 4_500, 6_500, 28, 10, true);
        simpan(connection, "BRG-010", "Detergen Bubuk 1 kg", rumah, "kg", 18_000, 22_000, 18, 6, true);
        simpan(connection, "BRG-011", "Sampo Sachet", perawatan, "sachet", 900, 1_500, 8, 20, true);
        simpan(connection, "BRG-012", "Biskuit Kaleng", makanan, "kaleng", 6_500, 9_000, 35, 10, true);
        simpan(connection, "BRG-013", "Susu UHT 1 L", minuman, "kotak", 17_000, 20_000, 16, 6, true);
        simpan(connection, "BRG-014", "Tepung Terigu 1 kg", sembako, "kg", 10_000, 12_000, 24, 8, true);
        simpan(connection, "BRG-015", "Kecap Manis Lama", sembako, "botol", 6_000, 8_000, 0, 5, false);
    }

    private void seedPengaturan(Connection connection) throws Exception {
        if (count(connection, "pengaturan") > 0) {
            return;
        }
        Map<String, String> values = Map.of(
                "toko.nama", "TOKO SINAR MART",
                "toko.alamat1", "Jl. Melati Raya No. 45, RT 004/RW 006",
                "toko.alamat2", "Jurangmangu Timur, Pondok Aren",
                "toko.alamat3", "Kota Tangerang Selatan, Banten 15222",
                "struk.footer", "Terima kasih, selamat belanja",
                "pajak.persen", "0"
        );
        for (Map.Entry<String, String> entry : values.entrySet()) {
            settingsRepo.set(connection, entry.getKey(), entry.getValue());
        }
    }

    private void simpan(Connection connection, String kode, String nama, long kategoriId, String satuan,
                        long hargaBeli, long hargaJual, int stok, int stokMinimum, boolean aktif) throws Exception {
        Barang b = new Barang(kode, nama, hargaBeli, hargaJual, stok, stokMinimum);
        b.setKategoriId(kategoriId);
        b.setSatuan(satuan);
        b.setAktif(aktif);
        barangRepo.insert(connection, b);
    }

    private long kategoriId(Connection connection, String nama) throws Exception {
        try (PreparedStatement ps = connection.prepareStatement("SELECT id FROM kategori WHERE nama=?")) {
            ps.setString(1, nama);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private int count(Connection connection, String table) throws Exception {
        try (PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM " + table);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public String ringkasan() {
        return db.read(connection -> "Pengguna=" + count(connection, "pengguna")
                + ", Barang=" + count(connection, "barang")
                + ", Kategori=" + count(connection, "kategori")
                + ", Pemasok=" + count(connection, "pemasok"));
    }
}
