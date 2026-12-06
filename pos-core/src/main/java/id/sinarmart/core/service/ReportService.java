package id.sinarmart.core.service;

import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.Shift;
import id.sinarmart.core.model.Transaksi;
import id.sinarmart.core.repo.BarangRepository;
import id.sinarmart.core.repo.ReturRepository;
import id.sinarmart.core.repo.ShiftRepository;
import id.sinarmart.core.repo.TransaksiRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ReportService {
    private final Database db;
    private final TransaksiRepository transaksiRepo;
    private final ReturRepository returRepo;
    private final BarangRepository barangRepo;
    private final ShiftRepository shiftRepo;

    public ReportService(Database db, TransaksiRepository transaksiRepo, ReturRepository returRepo,
                         BarangRepository barangRepo, ShiftRepository shiftRepo) {
        this.db = db;
        this.transaksiRepo = transaksiRepo;
        this.returRepo = returRepo;
        this.barangRepo = barangRepo;
        this.shiftRepo = shiftRepo;
    }

    public Laporan laporan(LocalDate mulai, LocalDate selesai) {
        LocalDateTime start = TimeUtil.startOfDay(mulai);
        LocalDateTime end = TimeUtil.endOfDay(selesai);
        return db.read(connection -> {
            Laporan laporan = new Laporan();
            laporan.mulai = mulai;
            laporan.selesai = selesai;
            laporan.penjualan = transaksiRepo.summary(connection, start, end);
            laporan.refund = returRepo.sumRefund(connection, start, end);
            laporan.produkTerlaris = transaksiRepo.topProducts(connection, start, end, 10);
            laporan.stokMenipis = barangRepo.findLowStock(connection);
            laporan.transaksi = transaksiRepo.listBetween(connection, start, end);
            laporan.penjualanBersih = laporan.penjualan.total - laporan.refund;
            laporan.labaBersih = laporan.penjualan.labaKotor - laporan.refund;
            return laporan;
        });
    }

    public Laporan hariIni() {
        return laporan(TimeUtil.today(), TimeUtil.today());
    }

    public List<Shift> shiftHariIni() {
        LocalDate today = TimeUtil.today();
        return db.read(connection -> shiftRepo.findByDate(connection, TimeUtil.startOfDay(today), TimeUtil.endOfDay(today)));
    }

    public static class Laporan {
        public LocalDate mulai;
        public LocalDate selesai;
        public TransaksiRepository.SalesSummary penjualan;
        public long refund;
        public long penjualanBersih;
        public long labaBersih;
        public List<TransaksiRepository.ProductSales> produkTerlaris;
        public List<Barang> stokMenipis;
        public List<Transaksi> transaksi;
    }
}
