package id.sinarmart.core.service;

import id.sinarmart.common.error.NotFoundException;
import id.sinarmart.common.error.ValidationException;
import id.sinarmart.common.model.Role;
import id.sinarmart.common.model.StatusPenerimaan;
import id.sinarmart.common.model.StatusPesanan;
import id.sinarmart.common.model.StatusReturPemasok;
import id.sinarmart.common.model.TipePembayaranPemasok;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.DetailPenerimaan;
import id.sinarmart.core.model.DetailPesanan;
import id.sinarmart.core.model.PembayaranPemasok;
import id.sinarmart.core.model.PenerimaanBarang;
import id.sinarmart.core.model.PesananPembelian;
import id.sinarmart.core.model.ReturPemasok;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.repo.AuditRepository;
import id.sinarmart.core.repo.BarangRepository;
import id.sinarmart.core.repo.ProcurementRepository;
import id.sinarmart.core.util.Ids;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ProcurementService {
    private final Database db;
    private final ProcurementRepository procurementRepo;
    private final BarangRepository barangRepo;
    private final AuditRepository auditRepo;
    private final AuthService auth;

    public ProcurementService(Database db, ProcurementRepository procurementRepo,
                              BarangRepository barangRepo, AuditRepository auditRepo, AuthService auth) {
        this.db = db;
        this.procurementRepo = procurementRepo;
        this.barangRepo = barangRepo;
        this.auditRepo = auditRepo;
        this.auth = auth;
    }

    public record OrderLine(long barangId, int qty) {
    }

    public record ReceiveLine(long barangId, int qtyFaktur, int qtyBaik, int qtyRusak, long hargaBeli) {
    }

    public PesananPembelian buatPesanan(Session session, long pemasokId, List<OrderLine> lines) {
        auth.require(session, Role.ADMIN_GUDANG, Role.PEMILIK);
        if (lines == null || lines.isEmpty()) {
            throw new ValidationException("Pesanan harus memiliki minimal satu barang.");
        }
        return db.inTransaction(connection -> {
            PesananPembelian po = new PesananPembelian();
            LocalDate today = LocalDate.now(TimeUtil.ZONE);
            po.setNomor(Ids.pesanan(today, procurementRepo.nextPesanan(connection, today)));
            po.setPemasokId(pemasokId);
            po.setTanggal(TimeUtil.now());
            po.setStatus(StatusPesanan.DIPESAN);
            for (OrderLine line : lines) {
                if (line.qty() <= 0) {
                    throw new ValidationException("Qty pesanan harus lebih dari 0.");
                }
                Barang barang = barangRepo.findById(connection, line.barangId())
                        .orElseThrow(() -> new NotFoundException("Barang pesanan tidak ditemukan."));
                DetailPesanan d = new DetailPesanan();
                d.setBarangId(barang.getId());
                d.setKodeBarang(barang.getKode());
                d.setNamaBarang(barang.getNama());
                d.setQty(line.qty());
                d.setHargaBeli(barang.getHargaBeli());
                po.getDetails().add(d);
            }
            po.hitungTotal();
            procurementRepo.insertPesanan(connection, po);
            auditRepo.log(connection, session.getPengguna().getNama(), "BUAT_PESANAN",
                    po.getNomor() + " total " + Money.rupiah(po.getTotal()));
            return po;
        });
    }

    public PenerimaanBarang terimaBarang(Session session, long pesananId, long pemasokId, String faktur,
                                         List<ReceiveLine> lines, String catatan) {
        auth.require(session, Role.ADMIN_GUDANG, Role.PEMILIK);
        if (faktur == null || faktur.isBlank()) {
            throw new ValidationException("Nomor faktur pemasok wajib diisi.");
        }
        if (lines == null || lines.isEmpty()) {
            throw new ValidationException("Penerimaan harus memiliki minimal satu barang.");
        }
        return db.inTransaction(connection -> {
            PenerimaanBarang pb = new PenerimaanBarang();
            LocalDate today = LocalDate.now(TimeUtil.ZONE);
            pb.setNomor(Ids.penerimaan(today, procurementRepo.nextPenerimaan(connection, today)));
            pb.setPesananId(pesananId);
            pb.setPemasokId(pemasokId);
            pb.setFaktur(faktur);
            pb.setTanggal(TimeUtil.now());
            pb.setCatatan(catatan);
            boolean menungguPersetujuan = false;
            int totalRusak = 0;
            for (ReceiveLine line : lines) {
                if (line.qtyFaktur() <= 0 || line.qtyBaik() < 0 || line.qtyRusak() < 0) {
                    throw new ValidationException("Qty faktur harus lebih dari 0 dan qty baik/rusak tidak boleh negatif.");
                }
                if (line.qtyBaik() + line.qtyRusak() > line.qtyFaktur()) {
                    throw new ValidationException("Qty baik + rusak tidak boleh melebihi qty faktur.");
                }
                Barang barang = barangRepo.findById(connection, line.barangId())
                        .orElseThrow(() -> new NotFoundException("Barang penerimaan tidak ditemukan."));
                DetailPenerimaan d = new DetailPenerimaan();
                d.setBarangId(barang.getId());
                d.setKodeBarang(barang.getKode());
                d.setNamaBarang(barang.getNama());
                d.setQtyFaktur(line.qtyFaktur());
                d.setQtyBaik(line.qtyBaik());
                d.setQtyRusak(line.qtyRusak());
                d.setQtyDiganti(0);
                d.setHargaBeli(line.hargaBeli());
                pb.getDetails().add(d);
                totalRusak += line.qtyRusak();
                // Barang rusak tidak dianggap selisih bila jumlah baik + rusak tetap sama
                // dengan faktur. Yang menunggu Pemilik hanya kekurangan qty.
                if (line.qtyBaik() + line.qtyRusak() != line.qtyFaktur()) {
                    menungguPersetujuan = true;
                }
            }
            if (menungguPersetujuan) {
                pb.setStatus(StatusPenerimaan.MENUNGGU);
            } else {
                pb.setStatus(StatusPenerimaan.DISETUJUI);
                pb.setDisetujuiOleh(session.getPengguna().getNama() + " (otomatis)");
                pb.setWaktuApprove(TimeUtil.now());
            }
            procurementRepo.insertPenerimaan(connection, pb);

            // Barang baik langsung masuk stok; barang rusak masuk daftar retur pemasok.
            if (!menungguPersetujuan) {
                tambahStok(connection, pb, pb.getDisetujuiOleh());
                if (pesananId > 0) {
                    procurementRepo.updatePesananStatus(connection, pesananId, StatusPesanan.SELESAI);
                }
            } else if (pesananId > 0) {
                procurementRepo.updatePesananStatus(connection, pesananId, StatusPesanan.DITERIMA_SEBAGIAN);
            }
            if (totalRusak > 0 && !menungguPersetujuan) {
                for (DetailPenerimaan d : pb.getDetails()) {
                    if (d.getQtyRusak() > 0) {
                        buatReturPemasok(connection, pb, d);
                    }
                }
            }
            auditRepo.log(connection, session.getPengguna().getNama(), "TERIMA_BARANG",
                    pb.getNomor() + " faktur " + faktur
                            + (menungguPersetujuan ? " (menunggu persetujuan Pemilik)" : "")
                            + (totalRusak > 0 ? " retur pemasok " + totalRusak + " unit" : ""));
            return pb;
        });
    }

    public void setujuiPenerimaan(Session session, long penerimaanId) {
        auth.require(session, Role.PEMILIK);
        db.inTransaction(connection -> {
            PenerimaanBarang pb = procurementRepo.findPenerimaan(connection, penerimaanId)
                    .orElseThrow(() -> new NotFoundException("Penerimaan tidak ditemukan."));
            if (pb.getStatus() != StatusPenerimaan.MENUNGGU) {
                throw new ValidationException("Penerimaan ini sudah diproses.");
            }
            tambahStok(connection, pb, session.getPengguna().getNama());
            for (DetailPenerimaan d : pb.getDetails()) {
                if (d.getQtyRusak() > 0) {
                    buatReturPemasok(connection, pb, d);
                }
            }
            procurementRepo.updatePenerimaanStatus(connection, pb.getId(), StatusPenerimaan.DISETUJUI,
                    session.getPengguna().getNama());
            if (pb.getPesananId() > 0) {
                procurementRepo.updatePesananStatus(connection, pb.getPesananId(), StatusPesanan.SELESAI);
            }
            auditRepo.log(connection, session.getPengguna().getNama(), "SETUJUI_PENERIMAAN", pb.getNomor());
            return null;
        });
    }

    public void tolakPenerimaan(Session session, long penerimaanId) {
        auth.require(session, Role.PEMILIK);
        db.inTransaction(connection -> {
            PenerimaanBarang pb = procurementRepo.findPenerimaan(connection, penerimaanId)
                    .orElseThrow(() -> new NotFoundException("Penerimaan tidak ditemukan."));
            if (pb.getStatus() != StatusPenerimaan.MENUNGGU) {
                throw new ValidationException("Penerimaan ini sudah diproses.");
            }
            procurementRepo.updatePenerimaanStatus(connection, pb.getId(), StatusPenerimaan.DITOLAK,
                    session.getPengguna().getNama());
            auditRepo.log(connection, session.getPengguna().getNama(), "TOLAK_PENERIMAAN", pb.getNomor());
            return null;
        });
    }

    public void catatPembayaran(Session session, long penerimaanId, TipePembayaranPemasok tipe,
                                long jumlah, LocalDate jatuhTempo) {
        auth.require(session, Role.PEMILIK, Role.ADMIN_GUDANG);
        if (jumlah <= 0) {
            throw new ValidationException("Jumlah pembayaran harus lebih dari 0.");
        }
        if (tipe == TipePembayaranPemasok.UTANG && jatuhTempo == null) {
            throw new ValidationException("Pembayaran utang wajib memiliki tanggal jatuh tempo.");
        }
        db.inTransaction(connection -> {
            PenerimaanBarang pb = procurementRepo.findPenerimaan(connection, penerimaanId)
                    .orElseThrow(() -> new NotFoundException("Penerimaan tidak ditemukan."));
            if (pb.getStatus() != StatusPenerimaan.DISETUJUI) {
                throw new ValidationException("Penerimaan belum disetujui.");
            }
            PembayaranPemasok p = new PembayaranPemasok();
            p.setPenerimaanId(penerimaanId);
            p.setTipe(tipe);
            p.setJumlah(jumlah);
            p.setJatuhTempo(tipe == TipePembayaranPemasok.UTANG ? jatuhTempo : null);
            p.setStatus(tipe == TipePembayaranPemasok.UTANG ? "BELUM_LUNAS" : "LUNAS");
            p.setWaktu(TimeUtil.now());
            procurementRepo.insertPembayaran(connection, p);
            auditRepo.log(connection, session.getPengguna().getNama(), "BAYAR_PEMASOK",
                    pb.getNomor() + " " + tipe + " " + Money.rupiah(jumlah));
            return null;
        });
    }

    public List<PesananPembelian> listPesanan() {
        return db.read(procurementRepo::listPesanan);
    }

    public List<PenerimaanBarang> listPenerimaan() {
        return db.read(connection -> procurementRepo.listPenerimaan(connection, null));
    }

    public List<PenerimaanBarang> listPenerimaanPending() {
        return db.read(connection -> procurementRepo.listPenerimaan(connection, "MENUNGGU"));
    }

    public List<ReturPemasok> listReturPemasok() {
        return db.read(connection -> procurementRepo.listReturPemasok(connection, null));
    }

    /**
     * Admin gudang mencatat bahwa barang pengganti dari pemasok sudah diterima.
     * Stok baru bertambah pada langkah ini, bukan saat barang cacat pertama kali diterima.
     */
    public void terimaPengganti(Session session, long returPemasokId) {
        auth.require(session, Role.ADMIN_GUDANG, Role.PEMILIK);
        db.inTransaction(connection -> {
            ReturPemasok retur = procurementRepo.findReturPemasok(connection, returPemasokId)
                    .orElseThrow(() -> new NotFoundException("Retur ke pemasok tidak ditemukan."));
            if (retur.getStatus() != StatusReturPemasok.MENUNGGU) {
                throw new ValidationException("Retur ke pemasok ini sudah diterima.");
            }
            Barang barang = barangRepo.findById(connection, retur.getBarangId())
                    .orElseThrow(() -> new NotFoundException("Barang retur pemasok tidak ditemukan."));
            int stokLama = barang.getStok();
            barang.tambahStok(retur.getQty());
            barangRepo.updateStok(connection, barang.getId(), barang.getStok());
            barangRepo.logPenyesuaian(connection, barang.getId(), stokLama, barang.getStok(),
                    "Barang pengganti retur pemasok " + retur.getNomor(), session.getPengguna().getNama());
            procurementRepo.tambahQtyDiganti(connection, retur.getDetailPenerimaanId(), retur.getQty());
            procurementRepo.tandaiReturPemasokDiterima(connection, retur.getId(), session.getPengguna().getNama());
            auditRepo.log(connection, session.getPengguna().getNama(), "TERIMA_RETUR_PEMASOK",
                    retur.getNomor() + " " + retur.getNamaBarang() + " x" + retur.getQty()
                            + " masuk stok");
            return null;
        });
    }

    private void buatReturPemasok(java.sql.Connection connection, PenerimaanBarang pb, DetailPenerimaan d)
            throws Exception {
        ReturPemasok retur = new ReturPemasok();
        LocalDate today = LocalDate.now(TimeUtil.ZONE);
        retur.setNomor(Ids.returPemasok(today, procurementRepo.nextReturPemasok(connection, today)));
        retur.setPenerimaanId(pb.getId());
        retur.setDetailPenerimaanId(d.getId());
        retur.setPemasokId(pb.getPemasokId());
        retur.setBarangId(d.getBarangId());
        retur.setKodeBarang(d.getKodeBarang());
        retur.setNamaBarang(d.getNamaBarang());
        retur.setQty(d.getQtyRusak());
        retur.setHargaBeli(d.getHargaBeli());
        retur.setStatus(StatusReturPemasok.MENUNGGU);
        retur.setAlasan("Barang cacat pada penerimaan " + pb.getNomor());
        retur.setWaktu(TimeUtil.now());
        procurementRepo.insertReturPemasok(connection, retur);
    }

    private void tambahStok(java.sql.Connection connection, PenerimaanBarang pb, String oleh) throws Exception {
        for (DetailPenerimaan d : pb.getDetails()) {
            if (d.getQtyBaik() <= 0) {
                continue;
            }
            Barang barang = barangRepo.findById(connection, d.getBarangId())
                    .orElseThrow(() -> new NotFoundException("Barang tidak ditemukan."));
            barang.tambahStok(d.getQtyBaik());
            barangRepo.updateStok(connection, barang.getId(), barang.getStok());
            barangRepo.logPenyesuaian(connection, barang.getId(), barang.getStok() - d.getQtyBaik(),
                    barang.getStok(), "Penerimaan " + pb.getNomor(), oleh);
        }
    }
}
