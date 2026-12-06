package id.sinarmart.core.service;

import id.sinarmart.common.dto.StrukData;
import id.sinarmart.common.dto.StrukItem;
import id.sinarmart.common.util.ReceiptFormatter;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.model.DetailTransaksi;
import id.sinarmart.core.model.Pembayaran;
import id.sinarmart.core.model.Transaksi;
import id.sinarmart.core.model.Tunai;
import id.sinarmart.core.repo.AuditRepository;
import id.sinarmart.core.repo.SettingsRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class StrukService {
    private final Database db;
    private final SettingsRepository settingsRepo;
    private final AuditRepository auditRepo;

    public StrukService(Database db, SettingsRepository settingsRepo, AuditRepository auditRepo) {
        this.db = db;
        this.settingsRepo = settingsRepo;
        this.auditRepo = auditRepo;
    }

    public StrukData buatData(Transaksi transaksi) {
        return db.read(connection -> {
            StrukData data = new StrukData();
            data.namaToko = settingsRepo.get(connection, "toko.nama", "TOKO SINAR MART");
            data.alamat.add(settingsRepo.get(connection, "toko.alamat1", "Jl. Melati Raya No. 45"));
            data.alamat.add(settingsRepo.get(connection, "toko.alamat2", "Jurangmangu Timur, Pondok Aren"));
            data.alamat.add(settingsRepo.get(connection, "toko.alamat3", "Tangerang Selatan 15222"));
            data.nomor = transaksi.getNomor();
            data.tanggal = TimeUtil.formatDateTime(transaksi.getWaktu());
            data.kasir = transaksi.getKasirNama();
            for (DetailTransaksi d : transaksi.getDetails()) {
                data.items.add(new StrukItem(d.getNamaBarang(), d.getQty(), d.getHargaJual(), d.getSubtotal()));
            }
            data.subtotal = transaksi.getSubtotal();
            data.diskonOtomatis = transaksi.getDiskonOtomatis();
            data.diskonManual = transaksi.getDiskonManual();
            data.pajakPersen = transaksi.getPajakPersen();
            data.pajakNominal = transaksi.getPajakNominal();
            data.total = transaksi.getTotal();
            Pembayaran p = transaksi.getPembayaran();
            if (p != null) {
                data.metode = p.getMetode().name();
                data.tunai = p instanceof Tunai tunai ? tunai.getUangDiterima() : 0;
                data.kembali = p.getKembalian();
            }
            data.footer = settingsRepo.get(connection, "struk.footer", "Terima kasih, selamat belanja");
            return data;
        });
    }

    public Path simpan(Transaksi transaksi, Path direktori, boolean salinan, int salinanKe, String aktor) {
        StrukData data = buatData(transaksi);
        data.salinan = salinan;
        data.salinanKe = salinanKe;
        data.waktuCetak = TimeUtil.formatDateTime(TimeUtil.now());
        String content = ReceiptFormatter.render(data);
        try {
            Files.createDirectories(direktori);
            String name = transaksi.getNomor() + (salinan ? "-SALINAN-" + salinanKe : "") + ".txt";
            Path path = direktori.resolve(name);
            Files.writeString(path, content.replace("\n", System.lineSeparator()), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            db.inTransaction(connection -> {
                auditRepo.log(connection, aktor, salinan ? "CETAK_ULANG_STRUK" : "CETAK_STRUK",
                        transaksi.getNomor() + " -> " + path.toAbsolutePath());
                return null;
            });
            return path;
        } catch (IOException e) {
            throw new IllegalStateException("Gagal menyimpan struk: " + e.getMessage(), e);
        }
    }
}
