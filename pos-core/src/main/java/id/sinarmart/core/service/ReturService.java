package id.sinarmart.core.service;

import id.sinarmart.common.error.NotFoundException;
import id.sinarmart.common.error.ReturnException;
import id.sinarmart.common.error.ValidationException;
import id.sinarmart.common.model.JenisDokumen;
import id.sinarmart.common.model.KondisiBarang;
import id.sinarmart.common.model.MetodePembayaran;
import id.sinarmart.common.model.Role;
import id.sinarmart.common.model.StatusRetur;
import id.sinarmart.common.model.StatusSync;
import id.sinarmart.common.util.Json;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.DetailRetur;
import id.sinarmart.core.model.DetailTransaksi;
import id.sinarmart.core.model.OutboxItem;
import id.sinarmart.core.model.Retur;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.model.Transaksi;
import id.sinarmart.core.repo.AuditRepository;
import id.sinarmart.core.repo.BarangRepository;
import id.sinarmart.core.repo.OutboxRepository;
import id.sinarmart.core.repo.ReturRepository;
import id.sinarmart.core.repo.ShiftRepository;
import id.sinarmart.core.repo.TransaksiRepository;
import id.sinarmart.core.util.Ids;
import id.sinarmart.core.util.PayloadMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class ReturService {
    private final Database db;
    private final ReturRepository returRepo;
    private final TransaksiRepository transaksiRepo;
    private final BarangRepository barangRepo;
    private final ShiftRepository shiftRepo;
    private final OutboxRepository outboxRepo;
    private final AuditRepository auditRepo;
    private final AuthService auth;
    private final Path outboxDir;

    public ReturService(Database db, ReturRepository returRepo, TransaksiRepository transaksiRepo,
                        BarangRepository barangRepo, ShiftRepository shiftRepo, OutboxRepository outboxRepo,
                        AuditRepository auditRepo, AuthService auth, Path outboxDir) {
        this.db = db;
        this.returRepo = returRepo;
        this.transaksiRepo = transaksiRepo;
        this.barangRepo = barangRepo;
        this.shiftRepo = shiftRepo;
        this.outboxRepo = outboxRepo;
        this.auditRepo = auditRepo;
        this.auth = auth;
        this.outboxDir = outboxDir;
    }

    public record ReturLine(long barangId, int qty, KondisiBarang kondisi) {
    }

    public Retur ajukan(Session session, String trxNomor, List<ReturLine> lines, String alasan) {
        auth.require(session, Role.KASIR, Role.PEMILIK);
        if (lines == null || lines.isEmpty()) {
            throw new ValidationException("Pilih minimal satu barang untuk diretur.");
        }
        if (alasan == null || alasan.isBlank()) {
            throw new ValidationException("Alasan retur wajib diisi.");
        }
        return db.inTransaction(connection -> {
            Transaksi trx = transaksiRepo.findByNomor(connection, trxNomor)
                    .orElseThrow(() -> new NotFoundException("Transaksi tidak ditemukan."));
            if (!trx.isLunas()) {
                throw new ReturnException("Transaksi belum lunas, tidak dapat diretur.");
            }
            if (trx.getWaktu().plusHours(48).isBefore(TimeUtil.now())) {
                throw new ReturnException("Retur melewati batas 2 hari (48 jam) dari waktu pembelian.");
            }
            Retur retur = new Retur();
            retur.setNomor(Ids.retur(LocalDate.now(TimeUtil.ZONE),
                    returRepo.nextSequence(connection, LocalDate.now(TimeUtil.ZONE))));
            retur.setTransaksiId(trx.getId());
            retur.setTrxNomor(trx.getNomor());
            retur.setKasirId(session.getPengguna().getId());
            retur.setKasirNama(session.getPengguna().getNama());
            retur.setShiftId(session.getShiftAktif() == null ? 0 : session.getShiftAktif().getId());
            retur.setWaktu(TimeUtil.now());
            retur.setAlasan(alasan);
            retur.setMetodeRefund(trx.getPembayaran() == null ? MetodePembayaran.TUNAI
                    : trx.getPembayaran().getMetode());
            retur.setStatus(StatusRetur.MENUNGGU);
            retur.setSyncStatus(StatusSync.MENUNGGU);
            retur.setIdempotencyKey(Ids.uuid());
            for (ReturLine line : lines) {
                if (line.qty() <= 0) {
                    throw new ValidationException("Qty retur harus lebih dari 0.");
                }
                DetailTransaksi detail = trx.getDetails().stream()
                        .filter(d -> d.getBarangId() == line.barangId())
                        .findFirst()
                        .orElseThrow(() -> new ValidationException("Barang tidak ada pada transaksi ini."));
                int sudah = returRepo.totalReturnedQty(connection, trx.getId(), line.barangId());
                if (sudah + line.qty() > detail.getQty()) {
                    throw new ReturnException("Qty retur " + detail.getNamaBarang()
                            + " melebihi jumlah yang dibeli (dibeli " + detail.getQty()
                            + ", sudah diretur " + sudah + ").");
                }
                DetailRetur dr = new DetailRetur();
                dr.setBarangId(detail.getBarangId());
                dr.setKodeBarang(detail.getKodeBarang());
                dr.setNamaBarang(detail.getNamaBarang());
                dr.setQty(line.qty());
                dr.setKondisi(line.kondisi());
                dr.setHargaJual(detail.getHargaJual());
                dr.setHargaBeli(detail.getHargaBeli());
                dr.setRefund(hitungRefund(trx, detail, line.qty()));
                retur.getDetails().add(dr);
            }
            retur.hitungTotalRefund();
            returRepo.insert(connection, retur);
            auditRepo.log(connection, session.getPengguna().getNama(), "AJUKAN_RETUR",
                    retur.getNomor() + " untuk " + trxNomor + " refund " + Money.rupiah(retur.getTotalRefund()));
            return retur;
        });
    }

    public void setujui(Session session, long returId) {
        auth.require(session, Role.PEMILIK);
        Retur disetujui = db.inTransaction(connection -> {
            Retur retur = returRepo.findById(connection, returId)
                    .orElseThrow(() -> new NotFoundException("Retur tidak ditemukan."));
            if (retur.getStatus() != StatusRetur.MENUNGGU) {
                throw new ReturnException("Retur ini sudah diproses.");
            }
            if (retur.getMetodeRefund() == MetodePembayaran.TUNAI) {
                var shift = shiftRepo.findOpen(connection, retur.getKasirId())
                        .orElseThrow(() -> new ReturnException(
                                "Kasir harus membuka shift untuk memproses refund tunai."));
                retur.setShiftId(shift.getId());
            }
            retur.setujui(session.getPengguna().getNama());
            for (DetailRetur detail : retur.getDetails()) {
                Barang barang = barangRepo.findById(connection, detail.getBarangId())
                        .orElseThrow(() -> new NotFoundException("Barang retur tidak ditemukan."));
                if (detail.getKondisi() == KondisiBarang.BAIK) {
                    barang.tambahStok(detail.getQty());
                    barangRepo.updateStok(connection, barang.getId(), barang.getStok());
                    barangRepo.logPenyesuaian(connection, barang.getId(),
                            barang.getStok() - detail.getQty(), barang.getStok(),
                            "Retur barang baik " + retur.getNomor(), session.getPengguna().getNama());
                } else {
                    auditRepo.log(connection, session.getPengguna().getNama(), "RETUR_BARANG_RUSAK",
                            retur.getNomor() + " " + detail.getNamaBarang() + " x" + detail.getQty()
                                    + " (kerugian " + Money.rupiah(detail.getHargaBeli() * detail.getQty()) + ")");
                }
            }
            returRepo.updateApproval(connection, retur);
            OutboxItem outbox = new OutboxItem();
            outbox.setJenis(JenisDokumen.RETUR);
            outbox.setRefId(retur.getId());
            outbox.setIdempotencyKey(retur.getIdempotencyKey());
            outbox.setPayload(Json.toJson(PayloadMapper.retur(retur)));
            outbox.setStatus(StatusSync.MENUNGGU);
            outbox.setCreatedAt(TimeUtil.now());
            outboxRepo.insert(connection, outbox);
            auditRepo.log(connection, session.getPengguna().getNama(), "SETUJUI_RETUR",
                    retur.getNomor() + " refund " + Money.rupiah(retur.getTotalRefund()));
            return retur;
        });
        tulisMirror(disetujui);
    }

    public void tolak(Session session, long returId) {
        auth.require(session, Role.PEMILIK);
        db.inTransaction(connection -> {
            Retur retur = returRepo.findById(connection, returId)
                    .orElseThrow(() -> new NotFoundException("Retur tidak ditemukan."));
            if (retur.getStatus() != StatusRetur.MENUNGGU) {
                throw new ReturnException("Retur ini sudah diproses.");
            }
            retur.tolak(session.getPengguna().getNama());
            returRepo.updateApproval(connection, retur);
            auditRepo.log(connection, session.getPengguna().getNama(), "TOLAK_RETUR", retur.getNomor());
            return null;
        });
    }

    public List<Retur> listPending() {
        return db.read(returRepo::listPending);
    }

    public List<Retur> listRecent(int limit) {
        return db.read(connection -> returRepo.listRecent(connection, limit));
    }

    public Retur findByNomor(String nomor) {
        return db.read(connection -> returRepo.findByNomor(connection, nomor)
                .orElseThrow(() -> new NotFoundException("Retur tidak ditemukan.")));
    }

    public static long hitungRefund(Transaksi trx, DetailTransaksi detail, int qty) {
        if (trx.getSubtotal() <= 0) {
            return 0;
        }
        BigDecimal proporsi = BigDecimal.valueOf(trx.getTotal())
                .divide(BigDecimal.valueOf(trx.getSubtotal()), 8, RoundingMode.HALF_UP);
        BigDecimal nilaiBaris = BigDecimal.valueOf(detail.getSubtotal()).multiply(proporsi);
        BigDecimal refund = nilaiBaris
                .multiply(BigDecimal.valueOf(qty))
                .divide(BigDecimal.valueOf(detail.getQty()), 0, RoundingMode.HALF_UP);
        return refund.longValueExact();
    }

    private void tulisMirror(Retur retur) {
        try {
            Files.createDirectories(outboxDir);
            Files.writeString(outboxDir.resolve(retur.getNomor() + "-" + retur.getIdempotencyKey() + ".json"),
                    Json.toJson(PayloadMapper.retur(retur)));
        } catch (Exception ignored) {
        }
    }
}
