package id.sinarmart.core.service;

import id.sinarmart.common.error.ShiftException;
import id.sinarmart.common.error.ValidationException;
import id.sinarmart.common.model.Role;
import id.sinarmart.common.model.TipeMutasiKas;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.model.MutasiKas;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.model.Shift;
import id.sinarmart.core.repo.AuditRepository;
import id.sinarmart.core.repo.ShiftRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class ShiftService {
    private final Database db;
    private final ShiftRepository repo;
    private final AuditRepository auditRepo;
    private final AuthService auth;

    public ShiftService(Database db, ShiftRepository repo, AuditRepository auditRepo, AuthService auth) {
        this.db = db;
        this.repo = repo;
        this.auditRepo = auditRepo;
        this.auth = auth;
    }

    public Shift bukaShift(Session session, long modalAwal) {
        auth.require(session, Role.KASIR, Role.PEMILIK);
        if (modalAwal < 0) {
            throw new ValidationException("Modal awal tidak boleh negatif.");
        }
        Shift shift = db.inTransaction(connection -> {
            if (repo.findOpen(connection, session.getPengguna().getId()).isPresent()) {
                throw new ShiftException("Kasir ini masih memiliki shift terbuka. Tutup shift terlebih dahulu.");
            }
            Shift baru = new Shift();
            baru.setKasirId(session.getPengguna().getId());
            baru.setKasirNama(session.getPengguna().getNama());
            baru.setWaktuBuka(TimeUtil.now());
            baru.setModalAwal(modalAwal);
            baru.setId(repo.insert(connection, baru));
            auditRepo.log(connection, session.getPengguna().getNama(), "BUKA_SHIFT",
                    "Modal awal " + Money.rupiah(modalAwal));
            return baru;
        });
        session.setShiftAktif(shift);
        return shift;
    }

    public Optional<Shift> shiftTerbuka(Session session) {
        return db.read(connection -> repo.findOpen(connection, session.getPengguna().getId()));
    }

    public Shift muatShiftBerjalan(Session session) {
        return db.inTransaction(connection -> {
            Shift shift = repo.findOpen(connection, session.getPengguna().getId())
                    .orElseThrow(() -> new ShiftException("Belum ada shift terbuka. Buka shift terlebih dahulu."));
            isiTotal(connection, shift);
            session.setShiftAktif(shift);
            return shift;
        });
    }

    public Shift previewTutup(Session session) {
        return muatShiftBerjalan(session);
    }

    public void tutupShift(Session session, long uangFisik, String catatan) {
        auth.require(session, Role.KASIR, Role.PEMILIK);
        if (uangFisik < 0) {
            throw new ValidationException("Uang fisik tidak boleh negatif.");
        }
        if (catatan == null || catatan.isBlank()) {
            catatan = "-";
        }
        String finalCatatan = catatan;
        db.inTransaction(connection -> {
            Shift shift = repo.findOpen(connection, session.getPengguna().getId())
                    .orElseThrow(() -> new ShiftException("Tidak ada shift terbuka."));
            isiTotal(connection, shift);
            long selisih = shift.hitungSelisih(uangFisik);
            shift.setUangFisik(uangFisik);
            shift.setSelisih(selisih);
            shift.setCatatan(finalCatatan);
            shift.setWaktuTutup(TimeUtil.now());
            repo.close(connection, shift);
            auditRepo.log(connection, session.getPengguna().getNama(), "TUTUP_SHIFT",
                    "Seharusnya " + Money.rupiah(shift.uangSeharusnya()) + ", fisik " + Money.rupiah(uangFisik)
                            + ", selisih " + Money.rupiah(selisih));
            return null;
        });
        session.setShiftAktif(null);
    }

    public void catatMutasi(Session session, TipeMutasiKas tipe, long jumlah, String alasan, String disetujuiOleh) {
        auth.require(session, Role.KASIR, Role.PEMILIK);
        if (tipe == TipeMutasiKas.REFUND) {
            throw new ValidationException("Refund hanya dibuat otomatis dari proses retur.");
        }
        if (jumlah <= 0) {
            throw new ValidationException("Jumlah mutasi harus lebih dari 0.");
        }
        if (alasan == null || alasan.isBlank()) {
            throw new ValidationException("Alasan mutasi kas wajib diisi.");
        }
        db.inTransaction(connection -> {
            Shift shift = repo.findOpen(connection, session.getPengguna().getId())
                    .orElseThrow(() -> new ShiftException("Tidak ada shift terbuka."));
            MutasiKas mutasi = new MutasiKas(shift.getId(), tipe, jumlah, alasan,
                    disetujuiOleh == null || disetujuiOleh.isBlank() ? session.getPengguna().getNama() : disetujuiOleh,
                    TimeUtil.now());
            repo.insertMutasi(connection, mutasi);
            auditRepo.log(connection, session.getPengguna().getNama(), "MUTASI_KAS_" + tipe.name(),
                    Money.rupiah(jumlah) + " - " + alasan);
            return null;
        });
    }

    public List<MutasiKas> mutasi(long shiftId) {
        return db.read(connection -> repo.findMutasi(connection, shiftId));
    }

    public List<Shift> listByDate(LocalDate date) {
        return db.read(connection -> repo.findByDate(connection, TimeUtil.startOfDay(date), TimeUtil.endOfDay(date)));
    }

    /** Riwayat semua shift kasir untuk Pemilik, lengkap dengan total keuangan terbaru. */
    public List<Shift> riwayatShift(Session session, LocalDate mulai, LocalDate selesai) {
        auth.require(session, Role.PEMILIK);
        if (mulai == null || selesai == null || selesai.isBefore(mulai)) {
            throw new ValidationException("Rentang tanggal riwayat shift tidak valid.");
        }
        return db.inTransaction(connection -> {
            List<Shift> shifts = repo.findByDate(connection, TimeUtil.startOfDay(mulai), TimeUtil.endOfDay(selesai));
            for (Shift shift : shifts) {
                isiTotal(connection, shift);
            }
            return shifts;
        });
    }

    /** Detail satu shift untuk Pemilik, termasuk total kas dan transaksi terkini. */
    public Shift detailShift(Session session, long shiftId) {
        auth.require(session, Role.PEMILIK);
        return db.inTransaction(connection -> {
            Shift shift = repo.findById(connection, shiftId)
                    .orElseThrow(() -> new ShiftException("Shift tidak ditemukan."));
            isiTotal(connection, shift);
            return shift;
        });
    }

    private void isiTotal(java.sql.Connection connection, Shift shift) throws java.sql.SQLException {
        ShiftRepository.ShiftTotals t = repo.totals(connection, shift.getId());
        shift.setTotalTunai(t.tunai);
        shift.setTotalNonTunai(t.nonTunai);
        shift.setTotalRefundTunai(t.refundTunai);
        shift.setTotalAmbilKas(t.ambilKas);
        shift.setTotalSetorKas(t.setorKas);
        shift.setJumlahTransaksi(t.jumlahTransaksi);
    }
}
