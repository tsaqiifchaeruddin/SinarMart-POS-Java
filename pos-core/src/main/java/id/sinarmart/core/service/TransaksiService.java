package id.sinarmart.core.service;

import id.sinarmart.common.error.NotFoundException;
import id.sinarmart.common.error.ShiftException;
import id.sinarmart.common.error.ValidationException;
import id.sinarmart.common.model.JenisDokumen;
import id.sinarmart.common.model.Role;
import id.sinarmart.common.model.StatusSync;
import id.sinarmart.common.util.Json;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.DetailTransaksi;
import id.sinarmart.core.model.OutboxItem;
import id.sinarmart.core.model.Pembayaran;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.model.Shift;
import id.sinarmart.core.model.Transaksi;
import id.sinarmart.core.repo.AuditRepository;
import id.sinarmart.core.repo.BarangRepository;
import id.sinarmart.core.repo.OutboxRepository;
import id.sinarmart.core.repo.SettingsRepository;
import id.sinarmart.core.repo.ShiftRepository;
import id.sinarmart.core.repo.TransaksiRepository;
import id.sinarmart.core.util.Ids;
import id.sinarmart.core.util.PayloadMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class TransaksiService {
    private final Database db;
    private final BarangRepository barangRepo;
    private final TransaksiRepository transaksiRepo;
    private final ShiftRepository shiftRepo;
    private final OutboxRepository outboxRepo;
    private final SettingsRepository settingsRepo;
    private final AuditRepository auditRepo;
    private final AuthService auth;
    private final Path outboxDir;

    public TransaksiService(Database db, BarangRepository barangRepo, TransaksiRepository transaksiRepo,
                            ShiftRepository shiftRepo, OutboxRepository outboxRepo, SettingsRepository settingsRepo,
                            AuditRepository auditRepo, AuthService auth, Path outboxDir) {
        this.db = db;
        this.barangRepo = barangRepo;
        this.transaksiRepo = transaksiRepo;
        this.shiftRepo = shiftRepo;
        this.outboxRepo = outboxRepo;
        this.settingsRepo = settingsRepo;
        this.auditRepo = auditRepo;
        this.auth = auth;
        this.outboxDir = outboxDir;
    }

    public Transaksi buatKeranjang(Session session) {
        auth.require(session, Role.KASIR, Role.PEMILIK);
        if (session.getShiftAktif() == null || !session.getShiftAktif().isBuka()) {
            throw new ShiftException("Buka shift terlebih dahulu sebelum melayani penjualan.");
        }
        Transaksi t = new Transaksi();
        t.setShiftId(session.getShiftAktif().getId());
        t.setKasirId(session.getPengguna().getId());
        t.setKasirNama(session.getPengguna().getNama());
        t.setWaktu(TimeUtil.now());
        t.setIdempotencyKey(Ids.uuid());
        return t;
    }

    public void tambahBarang(Transaksi transaksi, Barang barang, int qty) {
        transaksi.tambahBarang(barang, qty);
        transaksi.hitungTotal(pajakPersen(), transaksi.getDiskonManual());
    }

    public void ubahQty(Transaksi transaksi, Barang barang, int qty) {
        transaksi.ubahQty(barang.getId(), qty, barang);
        transaksi.hitungTotal(pajakPersen(), transaksi.getDiskonManual());
    }

    public void batalkanItem(Transaksi transaksi, long barangId) {
        transaksi.batalkanItem(barangId);
        transaksi.hitungTotal(pajakPersen(), transaksi.getDiskonManual());
    }

    public void hitungTotal(Transaksi transaksi, long diskonManual) {
        transaksi.hitungTotal(pajakPersen(), diskonManual);
    }

    public long pajakPersenDoubleToLong() {
        return 0;
    }

    public double pajakPersen() {
        return db.read(connection -> settingsRepo.getDouble(connection, "pajak.persen", 0));
    }

    public Transaksi bayar(Session session, Transaksi transaksi, Pembayaran pembayaran, long diskonManual,
                           String ownerUsername, String ownerPassword, String alasanDiskon) {
        auth.require(session, Role.KASIR, Role.PEMILIK);
        if (diskonManual > 0) {
            if (ownerUsername == null || ownerPassword == null || !auth.verifyOwner(ownerUsername, ownerPassword)) {
                throw new ValidationException("Diskon manual memerlukan persetujuan Pemilik (username/password).");
            }
            if (alasanDiskon == null || alasanDiskon.isBlank()) {
                throw new ValidationException("Alasan diskon manual wajib diisi.");
            }
            transaksi.setDiskonManualOleh(ownerUsername);
            transaksi.setDiskonManualAlasan(alasanDiskon);
        }
        double pajak = pajakPersen();
        Transaksi tersimpan = db.inTransaction(connection -> {
            Shift shift = shiftRepo.findOpen(connection, session.getPengguna().getId())
                    .orElseThrow(() -> new ShiftException("Shift sudah tidak terbuka."));
            if (shift.getId() != transaksi.getShiftId()) {
                throw new ShiftException("Transaksi ini bukan milik shift yang sedang terbuka.");
            }
            for (DetailTransaksi detail : transaksi.getDetails()) {
                Barang barang = barangRepo.findById(connection, detail.getBarangId())
                        .orElseThrow(() -> new NotFoundException("Barang " + detail.getKodeBarang() + " tidak ditemukan."));
                barang.cekStok(detail.getQty());
            }
            transaksi.setWaktu(TimeUtil.now());
            transaksi.lunasi(pembayaran, pajak, diskonManual);
            if (transaksi.getIdempotencyKey() == null || transaksi.getIdempotencyKey().isBlank()) {
                transaksi.setIdempotencyKey(Ids.uuid());
            }
            long seq = transaksiRepo.nextSequence(connection, LocalDate.now(TimeUtil.ZONE));
            transaksi.setNomor(Ids.trx(LocalDate.now(TimeUtil.ZONE), seq));
            transaksiRepo.insert(connection, transaksi);
            for (DetailTransaksi detail : transaksi.getDetails()) {
                Barang barang = barangRepo.findById(connection, detail.getBarangId()).orElseThrow();
                barang.kurangiStok(detail.getQty());
                barangRepo.updateStok(connection, barang.getId(), barang.getStok());
            }
            OutboxItem outbox = new OutboxItem();
            outbox.setJenis(JenisDokumen.TRANSAKSI);
            outbox.setRefId(transaksi.getId());
            outbox.setIdempotencyKey(transaksi.getIdempotencyKey());
            outbox.setPayload(Json.toJson(PayloadMapper.transaksi(transaksi)));
            outbox.setStatus(StatusSync.MENUNGGU);
            outbox.setCreatedAt(TimeUtil.now());
            outboxRepo.insert(connection, outbox);
            auditRepo.log(connection, session.getPengguna().getNama(), "TRANSAKSI_LUNAS",
                    transaksi.getNomor() + " total " + Money.rupiah(transaksi.getTotal())
                            + " via " + pembayaran.getMetode().label());
            return transaksi;
        });
        tulisMirror(tersimpan);
        return tersimpan;
    }

    private void tulisMirror(Transaksi transaksi) {
        try {
            Files.createDirectories(outboxDir);
            String name = transaksi.getNomor() + "-" + transaksi.getIdempotencyKey() + ".json";
            Files.writeString(outboxDir.resolve(name), Json.toJson(PayloadMapper.transaksi(transaksi)),
                    StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // Mirror JSON bersifat bukti tambahan; outbox database tetap menjadi sumber antrean.
        }
    }

    public Transaksi findByNomor(String nomor) {
        return db.read(connection -> transaksiRepo.findByNomor(connection, nomor)
                .orElseThrow(() -> new NotFoundException("Transaksi " + nomor + " tidak ditemukan.")));
    }

    public List<Transaksi> listRecent(int limit) {
        return db.read(connection -> transaksiRepo.listRecent(connection, limit));
    }

    public List<Transaksi> listByShift(long shiftId) {
        return db.read(connection -> transaksiRepo.listByShift(connection, shiftId));
    }
}
