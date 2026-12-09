package id.sinarmart.core;

import id.sinarmart.common.dto.StrukData;
import id.sinarmart.common.error.AccessDeniedException;
import id.sinarmart.common.error.AuthException;
import id.sinarmart.common.error.InsufficientStockException;
import id.sinarmart.common.error.InvalidPaymentException;
import id.sinarmart.common.error.ReturnException;
import id.sinarmart.common.error.ValidationException;
import id.sinarmart.common.model.KondisiBarang;
import id.sinarmart.common.model.MetodePembayaran;
import id.sinarmart.common.model.Role;
import id.sinarmart.common.model.StatusPenerimaan;
import id.sinarmart.common.model.StatusPesanan;
import id.sinarmart.common.model.StatusReturPemasok;
import id.sinarmart.common.model.TipePembayaranPemasok;
import id.sinarmart.common.util.ReceiptFormatter;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.NonTunai;
import id.sinarmart.core.model.Pemasok;
import id.sinarmart.core.model.PenerimaanBarang;
import id.sinarmart.core.model.PesananPembelian;
import id.sinarmart.core.model.Retur;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.model.Shift;
import id.sinarmart.core.model.Transaksi;
import id.sinarmart.core.model.Tunai;
import id.sinarmart.core.repo.AuditRepository;
import id.sinarmart.core.repo.BarangRepository;
import id.sinarmart.core.repo.OutboxRepository;
import id.sinarmart.core.repo.ProcurementRepository;
import id.sinarmart.core.repo.ReturRepository;
import id.sinarmart.core.repo.SettingsRepository;
import id.sinarmart.core.repo.ShiftRepository;
import id.sinarmart.core.repo.TransaksiRepository;
import id.sinarmart.core.repo.UserRepository;
import id.sinarmart.core.seed.Seeder;
import id.sinarmart.core.service.AuthService;
import id.sinarmart.core.service.BarangService;
import id.sinarmart.core.service.ProcurementService;
import id.sinarmart.core.service.ReturService;
import id.sinarmart.core.service.ServerGateway;
import id.sinarmart.core.service.SettingsService;
import id.sinarmart.core.service.ShiftService;
import id.sinarmart.core.service.StrukService;
import id.sinarmart.core.service.SyncService;
import id.sinarmart.core.service.TransaksiService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CoreFlowTest {
    @TempDir
    Path tempDir;

    Database db;
    UserRepository userRepo;
    BarangRepository barangRepo;
    TransaksiRepository transaksiRepo;
    ShiftRepository shiftRepo;
    ReturRepository returRepo;
    ProcurementRepository procurementRepo;
    OutboxRepository outboxRepo;
    SettingsRepository settingsRepo;
    AuditRepository auditRepo;

    AuthService auth;
    BarangService barangService;
    ShiftService shiftService;
    TransaksiService transaksiService;
    ReturService returService;
    ProcurementService procurementService;
    SettingsService settingsService;
    StrukService strukService;
    SyncService syncService;
    Seeder seeder;

    Session owner;
    Session kasir;
    Session admin;
    Barang beras;
    Barang minyak;
    Barang teh;

    @BeforeEach
    void setUp() throws Exception {
        db = new Database("jdbc:sqlite:" + tempDir.resolve("test.db"));
        db.initSchema();
        userRepo = new UserRepository();
        barangRepo = new BarangRepository();
        transaksiRepo = new TransaksiRepository();
        shiftRepo = new ShiftRepository();
        returRepo = new ReturRepository();
        procurementRepo = new ProcurementRepository();
        outboxRepo = new OutboxRepository();
        settingsRepo = new SettingsRepository();
        auditRepo = new AuditRepository();

        auth = new AuthService(db, userRepo, auditRepo);
        barangService = new BarangService(db, barangRepo, auditRepo, auth);
        shiftService = new ShiftService(db, shiftRepo, auditRepo, auth);
        Path outbox = tempDir.resolve("outbox");
        transaksiService = new TransaksiService(db, barangRepo, transaksiRepo, shiftRepo, outboxRepo,
                settingsRepo, auditRepo, auth, outbox);
        returService = new ReturService(db, returRepo, transaksiRepo, barangRepo, shiftRepo, outboxRepo,
                auditRepo, auth, outbox);
        procurementService = new ProcurementService(db, procurementRepo, barangRepo, auditRepo, auth);
        settingsService = new SettingsService(db, settingsRepo, auditRepo);
        strukService = new StrukService(db, settingsRepo, auditRepo);
        ServerGateway offlineGateway = new ServerGateway() {
            @Override
            public boolean online() {
                return false;
            }

            @Override
            public id.sinarmart.common.dto.SyncResponse kirimTransaksi(
                    id.sinarmart.common.dto.TransaksiPayload payload) {
                throw new IllegalStateException("offline");
            }

            @Override
            public id.sinarmart.common.dto.SyncResponse kirimRetur(
                    id.sinarmart.common.dto.ReturPayload payload) {
                throw new IllegalStateException("offline");
            }
        };
        syncService = new SyncService(db, outboxRepo, transaksiRepo, returRepo, offlineGateway);
        seeder = new Seeder(db, userRepo, barangRepo, settingsRepo);
        seeder.seedIfEmpty();

        owner = new Session(auth.login("pemilik", "owner123"));
        kasir = new Session(auth.login("kasir1", "kasir123"));
        admin = new Session(auth.login("gudang1", "gudang123"));
        shiftService.bukaShift(kasir, 200_000);
        beras = barangService.findByKode("BRG-001");
        minyak = barangService.findByKode("BRG-002");
        teh = barangService.findByKode("BRG-003");
    }

    private Transaksi examCart() {
        Transaksi t = transaksiService.buatKeranjang(kasir);
        transaksiService.tambahBarang(t, beras, 1);
        transaksiService.tambahBarang(t, minyak, 2);
        transaksiService.tambahBarang(t, teh, 3);
        return t;
    }

    private Transaksi payExam(long cash) {
        return transaksiService.bayar(kasir, examCart(), new Tunai(cash), 0, null, null, null);
    }

    @Test
    void seedMenghasilkanDataContohYangLengkap() {
        assertEquals(3, auth.listUsers().size());
        assertEquals(14, barangService.list(true).size());
        assertEquals(15, barangService.list(false).size());
        assertEquals("0", settingsService.get("pajak.persen", "x"));
        assertTrue(barangService.stokMenipis().stream().anyMatch(b -> b.getKode().equals("BRG-011")));
    }

    @Test
    void loginRoleMembedakanTigaAktor() {
        assertThrows(AuthException.class, () -> auth.loginRole("kasir1", "kasir123", Role.PEMILIK));
        assertEquals(Role.KASIR, auth.loginRole("kasir1", "kasir123", Role.KASIR).getRole());
        assertEquals(Role.ADMIN_GUDANG, auth.loginRole("gudang1", "gudang123", Role.ADMIN_GUDANG).getRole());
    }

    @Test
    void buktiSatuMenghitungDiskonDanKembalian() {
        Transaksi t = examCart();
        transaksiService.hitungTotal(t, 0);
        assertEquals(119_000, t.getSubtotal());
        assertEquals(5_950, t.getDiskonOtomatis());
        assertEquals(113_050, t.getTotal());

        Transaksi saved = transaksiService.bayar(kasir, t, new Tunai(120_000), 0, null, null, null);
        assertTrue(saved.isLunas());
        assertEquals(6_950, saved.getPembayaran().getKembalian());
        assertEquals("TRX-" + TimeUtil.TOKEN_DATE.format(TimeUtil.today()) + "-0001", saved.getNomor());
        assertEquals(39, barangService.findById(beras.getId()).getStok());
        assertEquals(8, barangService.findById(minyak.getId()).getStok());
    }

    @Test
    void diskonOtomatisHanyaDiAtasBatas() {
        Transaksi tepat = new Transaksi();
        Barang a = new Barang("A", "A", 50_000, 100_000, 5, 1);
        a.setId(991);
        tepat.tambahBarang(a, 1);
        assertEquals(100_000, tepat.getSubtotal());
        assertEquals(0, tepat.hitungDiskonOtomatis());
        Transaksi lebih = new Transaksi();
        Barang b = new Barang("B", "B", 50_000, 100_001, 5, 1);
        b.setId(992);
        lebih.tambahBarang(b, 1);
        assertEquals(5_000, lebih.hitungDiskonOtomatis());
    }

    @Test
    void tunaiKurangDitolakDanTidakMengurangiStok() {
        Transaksi t = examCart();
        assertThrows(InvalidPaymentException.class,
                () -> transaksiService.bayar(kasir, t, new Tunai(113_049), 0, null, null, null));
        assertEquals(40, barangService.findById(beras.getId()).getStok());
        assertEquals(0, transaksiService.listRecent(10).size());
    }

    @Test
    void nonTunaiHarusTepatDanMenyimpanReferensi() {
        Transaksi t = examCart();
        transaksiService.hitungTotal(t, 0);
        assertThrows(InvalidPaymentException.class,
                () -> new NonTunai(MetodePembayaran.QRIS, t.getTotal() + 1, "QR-1").validasi(t.getTotal()));
        assertThrows(InvalidPaymentException.class,
                () -> new NonTunai(MetodePembayaran.QRIS, t.getTotal(), "").validasi(t.getTotal()));
        Transaksi saved = transaksiService.bayar(kasir, t,
                new NonTunai(MetodePembayaran.QRIS, t.getTotal(), "QR-1"), 0, null, null, null);
        assertTrue(saved.getPembayaran() instanceof NonTunai);
        assertEquals("QR-1", saved.getPembayaran().getReferensi());
    }

    @Test
    void adminTidakBolehHargaJualDiBawahAtauSamaDenganHargaBeli() {
        Barang baru = new Barang("TST-01", "Uji Harga", 10_000, 10_000, 2, 1);
        baru.setKategoriId(barangService.kategori().get(0).getId());
        assertThrows(ValidationException.class, () -> barangService.simpan(admin, baru, null));

        baru.setKode("TST-02");
        baru.setHargaJual(9_000);
        assertThrows(ValidationException.class, () -> barangService.simpan(admin, baru, null));
    }

    @Test
    void pemilikBolehHargaDiBawahBiayaDenganAlasan() {
        Barang baru = new Barang("TST-03", "Promo Pemilik", 10_000, 9_000, 2, 1);
        baru.setKategoriId(barangService.kategori().get(0).getId());
        assertThrows(ValidationException.class, () -> barangService.simpan(owner, baru, " "));
        long id = barangService.simpan(owner, baru, "Promo akhir tahun");
        assertTrue(id > 0);
        assertEquals(9_000, barangService.findById(id).getHargaJual());
    }

    @Test
    void barcodeTidakBolehDipakaiLebihDariSatuBarang() {
        long kategori = barangService.kategori().get(0).getId();
        Barang pertama = new Barang("TST-BC-1", "Barang Barcode 1", 1_000, 2_000, 5, 1);
        pertama.setKategoriId(kategori);
        pertama.setBarcode("899000000001");
        long idPertama = barangService.simpan(admin, pertama, null);

        Barang kedua = new Barang("TST-BC-2", "Barang Barcode 2", 1_000, 2_000, 5, 1);
        kedua.setKategoriId(kategori);
        kedua.setBarcode("899000000001");
        assertThrows(ValidationException.class, () -> barangService.simpan(admin, kedua, null));

        Barang ketiga = new Barang("TST-BC-3", "Barang Barcode 3", 1_000, 2_000, 5, 1);
        ketiga.setKategoriId(kategori);
        long idKetiga = barangService.simpan(admin, ketiga, null);
        Barang ubah = barangService.findById(idKetiga);
        ubah.setBarcode("899000000001");
        assertThrows(ValidationException.class, () -> barangService.simpan(admin, ubah, null));

        Barang sendiri = barangService.findById(idPertama);
        sendiri.setNama("Barang Barcode 1 Diperbarui");
        assertEquals(idPertama, barangService.simpan(admin, sendiri, null));
    }

    @Test
    void pemilikDapatMelihatRiwayatDanDetailKeuanganShift() {
        payExam(120_000);
        Shift open = shiftService.muatShiftBerjalan(kasir);
        shiftService.tutupShift(kasir, 313_050, "tutup kas");

        List<Shift> riwayat = shiftService.riwayatShift(owner, TimeUtil.today(), TimeUtil.today());
        assertEquals(1, riwayat.size());
        Shift detail = shiftService.detailShift(owner, open.getId());
        assertEquals(113_050, detail.getTotalTunai());
        assertEquals(313_050, detail.uangSeharusnya());
        assertEquals(0, detail.getSelisih());
        assertThrows(AccessDeniedException.class,
                () -> shiftService.riwayatShift(kasir, TimeUtil.today(), TimeUtil.today()));
    }

    @Test
    void stokDicekUlangSaatPembayaran() {
        Transaksi t = examCart();
        barangService.sesuaikanStok(admin, beras.getId(), 0, "uji stok habis");
        assertThrows(InsufficientStockException.class,
                () -> transaksiService.bayar(kasir, t, new Tunai(120_000), 0, null, null, null));
        assertEquals(0, transaksiService.listRecent(10).size());
    }

    @Test
    void buktiLimaMenghitungSelisihDrawer() {
        payExam(120_000);
        var shift = shiftService.muatShiftBerjalan(kasir);
        assertEquals(313_050, shift.uangSeharusnya());
        shiftService.tutupShift(kasir, 308_050, "hitung fisik");
        var closed = shiftService.listByDate(TimeUtil.today()).stream()
                .filter(s -> s.getId() == shift.getId()).findFirst().orElseThrow();
        assertEquals(-5_000, closed.getSelisih());
        assertFalse(closed.isBuka());
    }

    @Test
    void returMembuatDokumenBaruDanMengubahStokSetelahDisetujui() {
        Transaksi saved = payExam(120_000);
        int stokSetelahJual = barangService.findById(beras.getId()).getStok();
        Retur retur = returService.ajukan(kasir, saved.getNomor(),
                List.of(new ReturService.ReturLine(beras.getId(), 1, KondisiBarang.BAIK)),
                "kemasan penyok");
        assertEquals(64_600, retur.getTotalRefund());
        assertEquals(stokSetelahJual, barangService.findById(beras.getId()).getStok());

        returService.setujui(owner, retur.getId());
        assertEquals(stokSetelahJual + 1, barangService.findById(beras.getId()).getStok());
        Transaksi asli = transaksiService.findByNomor(saved.getNomor());
        assertEquals(1, asli.getDetails().stream()
                .filter(d -> d.getBarangId() == beras.getId()).findFirst().orElseThrow().getQty());
        assertTrue(asli.isLunas());
    }

    @Test
    void returBarangRusakTidakMenambahStok() {
        Transaksi saved = payExam(120_000);
        int stok = barangService.findById(beras.getId()).getStok();
        Retur retur = returService.ajukan(kasir, saved.getNomor(),
                List.of(new ReturService.ReturLine(beras.getId(), 1, KondisiBarang.RUSAK)),
                "rusak");
        returService.setujui(owner, retur.getId());
        assertEquals(stok, barangService.findById(beras.getId()).getStok());
    }

    @Test
    void refundTunaiMemerlukanShiftKasirTerbuka() {
        Transaksi saved = payExam(120_000);
        shiftService.tutupShift(kasir, 313_050, "tutup");
        Retur retur = returService.ajukan(kasir, saved.getNomor(),
                List.of(new ReturService.ReturLine(beras.getId(), 1, KondisiBarang.BAIK)), "tes");
        assertThrows(ReturnException.class, () -> returService.setujui(owner, retur.getId()));
    }

    @Test
    void returMelewati48JamDitolak() {
        Transaksi saved = payExam(120_000);
        db.inTransaction(connection -> {
            try (var ps = connection.prepareStatement("UPDATE transaksi SET waktu=? WHERE id=?")) {
                ps.setString(1, TimeUtil.formatIso(saved.getWaktu().minusHours(49)));
                ps.setLong(2, saved.getId());
                ps.executeUpdate();
            }
            return null;
        });
        assertThrows(ReturnException.class, () -> returService.ajukan(kasir, saved.getNomor(),
                List.of(new ReturService.ReturLine(beras.getId(), 1, KondisiBarang.BAIK)), "telat"));
    }

    @Test
    void pajakDapatDiubahPemilik() {
        settingsService.simpanPajak(owner, 10);
        Transaksi t = examCart();
        transaksiService.hitungTotal(t, 0);
        assertEquals(11_305, t.getPajakNominal());
        assertEquals(124_355, t.getTotal());
    }

    @Test
    void nomorTransaksiBerurutanPerHari() {
        Transaksi satu = payExam(120_000);
        Transaksi dua = payExam(120_000);
        assertTrue(satu.getNomor().endsWith("-0001"));
        assertTrue(dua.getNomor().endsWith("-0002"));
        assertNotEquals(satu.getIdempotencyKey(), dua.getIdempotencyKey());
        assertEquals(2, syncService.semuaAntrean().size());
    }

    @Test
    void strukMencetakAlamatTotalDanSalinan() throws Exception {
        Transaksi saved = payExam(120_000);
        StrukData data = strukService.buatData(saved);
        String struk = ReceiptFormatter.render(data);
        assertTrue(struk.contains("TOKO SINAR MART"));
        assertTrue(struk.contains("113.050"));
        assertTrue(struk.contains("Melati Raya"));
        Path pertama = strukService.simpan(saved, tempDir.resolve("struk"), false, 0, "uji");
        Path salinan = strukService.simpan(saved, tempDir.resolve("struk"), true, 1, "uji");
        assertTrue(Files.exists(pertama));
        assertTrue(Files.readString(salinan).contains("SALINAN #1"));
    }

    @Test
    void penerimaanSesuaiFakturLangsungMenambahStok() {
        Pemasok supplier = barangService.pemasok().get(0);
        PesananPembelian po = procurementService.buatPesanan(admin, supplier.getId(),
                List.of(new ProcurementService.OrderLine(beras.getId(), 5)));
        assertEquals(StatusPesanan.DIPESAN, po.getStatus());
        int stokAwal = barangService.findById(beras.getId()).getStok();
        PenerimaanBarang pb = procurementService.terimaBarang(admin, po.getId(), supplier.getId(), "F-100",
                List.of(new ProcurementService.ReceiveLine(beras.getId(), 5, 5, 0, 60_000)), "sesuai");
        assertEquals(StatusPenerimaan.DISETUJUI, pb.getStatus());
        assertEquals(stokAwal + 5, barangService.findById(beras.getId()).getStok());
        assertEquals(StatusPesanan.SELESAI,
                procurementService.listPesanan().stream().filter(p -> p.getId() == po.getId())
                        .findFirst().orElseThrow().getStatus());
    }

    @Test
    void penerimaanSemuaRusakTidakMenambahStokDanMasukReturPemasok() {
        Pemasok supplier = barangService.pemasok().get(0);
        PesananPembelian po = procurementService.buatPesanan(admin, supplier.getId(),
                List.of(new ProcurementService.OrderLine(beras.getId(), 2)));
        int stokAwal = barangService.findById(beras.getId()).getStok();
        PenerimaanBarang pb = procurementService.terimaBarang(admin, po.getId(), supplier.getId(), "F-102",
                List.of(new ProcurementService.ReceiveLine(beras.getId(), 2, 0, 2, 60_000)), "rusak semua");
        assertEquals(StatusPenerimaan.DISETUJUI, pb.getStatus());
        assertEquals(stokAwal, barangService.findById(beras.getId()).getStok());

        var retur = procurementService.listReturPemasok().stream()
                .filter(r -> r.getPenerimaanId() == pb.getId()).toList();
        assertEquals(1, retur.size());
        assertEquals(2, retur.get(0).getQty());
        assertEquals(StatusReturPemasok.MENUNGGU, retur.get(0).getStatus());

        procurementService.terimaPengganti(admin, retur.get(0).getId());
        assertEquals(stokAwal + 2, barangService.findById(beras.getId()).getStok());
        assertEquals(StatusReturPemasok.DITERIMA,
                procurementService.listReturPemasok().stream()
                        .filter(r -> r.getId() == retur.get(0).getId()).findFirst().orElseThrow().getStatus());
    }

    @Test
    void penerimaanBarangRusakSebagianLangsungMasukReturDanStokBaikBertambah() {
        Pemasok supplier = barangService.pemasok().get(0);
        PesananPembelian po = procurementService.buatPesanan(admin, supplier.getId(),
                List.of(new ProcurementService.OrderLine(beras.getId(), 3)));
        int stokAwal = barangService.findById(beras.getId()).getStok();
        PenerimaanBarang pb = procurementService.terimaBarang(admin, po.getId(), supplier.getId(), "F-103",
                List.of(new ProcurementService.ReceiveLine(beras.getId(), 3, 2, 1, 60_000)), "sebagian rusak");
        assertEquals(StatusPenerimaan.DISETUJUI, pb.getStatus());
        assertEquals(stokAwal + 2, barangService.findById(beras.getId()).getStok());
        var retur = procurementService.listReturPemasok().stream()
                .filter(r -> r.getPenerimaanId() == pb.getId()).toList();
        assertEquals(1, retur.size());
        assertEquals(1, retur.get(0).getQty());
    }

    @Test
    void penerimaanKurangQtyMenungguPemilikDanBaruMenambahStokSetelahDisetujui() {
        Pemasok supplier = barangService.pemasok().get(0);
        PesananPembelian po = procurementService.buatPesanan(admin, supplier.getId(),
                List.of(new ProcurementService.OrderLine(beras.getId(), 3)));
        int stokAwal = barangService.findById(beras.getId()).getStok();
        PenerimaanBarang pb = procurementService.terimaBarang(admin, po.getId(), supplier.getId(), "F-101",
                List.of(new ProcurementService.ReceiveLine(beras.getId(), 3, 2, 0, 60_000)), "kurang");
        assertEquals(StatusPenerimaan.MENUNGGU, pb.getStatus());
        assertEquals(stokAwal, barangService.findById(beras.getId()).getStok());
        procurementService.setujuiPenerimaan(owner, pb.getId());
        assertEquals(stokAwal + 2, barangService.findById(beras.getId()).getStok());
    }
}
