package id.sinarmart.client.ui.common;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.model.StatusPenerimaan;
import id.sinarmart.common.model.StatusReturPemasok;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.DetailPenerimaan;
import id.sinarmart.core.model.PenerimaanBarang;
import id.sinarmart.core.model.PesananPembelian;
import id.sinarmart.core.model.ReturPemasok;
import id.sinarmart.core.model.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

public class PengadaanPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final boolean ownerMode;
    private final DefaultTableModel lowStockModel = Ui.model("Kode", "Nama", "Stok", "Minimum", "Saran Pesan");
    private final DefaultTableModel pesananModel = Ui.model("Nomor", "Pemasok", "Tanggal", "Status", "Total");
    private final DefaultTableModel penerimaanModel = Ui.model("Nomor", "Pemasok", "Faktur", "Status", "Nilai", "Tanggal");
    private final DefaultTableModel pendingModel = Ui.model("Nomor", "Pemasok", "Faktur", "Status", "Nilai", "Tanggal");
    private final DefaultTableModel returPemasokModel = Ui.model(
            "Nomor", "Tanggal", "Pemasok", "Penerimaan", "Barang", "Qty", "Nilai", "Status", "Diterima oleh");
    private final DefaultTableModel bayarModel = Ui.model("Nomor", "Pemasok", "Faktur", "Status", "Nilai", "Tanggal");
    private final JTable lowStockTable = new JTable(lowStockModel);
    private final JTable pesananTable = new JTable(pesananModel);
    private final JTable penerimaanTable = new JTable(penerimaanModel);
    private final JTable pendingTable = new JTable(pendingModel);
    private final JTable returPemasokTable = new JTable(returPemasokModel);
    private final JTable bayarTable = new JTable(bayarModel);
    private final List<Barang> lowStockData = new ArrayList<>();
    private final List<PesananPembelian> pesananData = new ArrayList<>();
    private final List<PenerimaanBarang> penerimaanData = new ArrayList<>();
    private final List<PenerimaanBarang> pendingData = new ArrayList<>();
    private final List<ReturPemasok> returPemasokData = new ArrayList<>();
    private final List<PenerimaanBarang> bayarData = new ArrayList<>();

    public PengadaanPanel(AppContext ctx, Session session, boolean ownerMode) {
        this.ctx = ctx;
        this.session = session;
        this.ownerMode = ownerMode;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new javax.swing.BoxLayout(heading, javax.swing.BoxLayout.Y_AXIS));
        heading.add(Theme.title("Pengadaan & Pemasok"));
        heading.add(Theme.subtitle("Pesanan pembelian, penerimaan barang, persetujuan Pemilik, dan pembayaran pemasok."));
        add(heading, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Stok Menipis", buildLowStockTab());
        tabs.addTab("Pesanan Pembelian", buildPesananTab());
        tabs.addTab("Penerimaan Barang", buildPenerimaanTab());
        tabs.addTab("Retur ke Pemasok", buildReturPemasokTab());
        if (ownerMode) {
            tabs.addTab("Persetujuan", buildPendingTab());
        }
        tabs.addTab("Pembayaran", buildBayarTab());
        add(tabs, BorderLayout.CENTER);
        refreshData();
    }

    private JPanel buildLowStockTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        Theme.styleTable(lowStockTable);
        Ui.formatColumns(lowStockTable, 100, 280, 70, 80, 110);
        panel.add(Theme.scroll(lowStockTable), BorderLayout.CENTER);
        JLabel hint = new JLabel("Barang di bawah stok minimum ditampilkan di sini. Qty saran dipakai saat membuat pesanan.");
        hint.setFont(Theme.FONT_SMALL);
        hint.setForeground(Theme.MUTED);
        panel.add(hint, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildPesananTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        Theme.styleTable(pesananTable);
        Ui.formatColumns(pesananTable, 120, 230, 130, 130, 110);
        panel.add(Theme.scroll(pesananTable), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton tambah = Theme.primary("+ Buat pesanan");
        tambah.addActionListener(e -> buatPesanan());
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        actions.add(tambah);
        actions.add(refresh);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildPenerimaanTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        Theme.styleTable(penerimaanTable);
        Ui.formatColumns(penerimaanTable, 120, 220, 100, 100, 100, 130);
        panel.add(Theme.scroll(penerimaanTable), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton terima = Theme.primary("+ Terima barang");
        terima.addActionListener(e -> terimaBarang());
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        actions.add(terima);
        actions.add(refresh);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildReturPemasokTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        Theme.styleTable(returPemasokTable);
        Ui.formatColumns(returPemasokTable, 130, 110, 150, 120, 220, 50, 100, 90, 140);
        panel.add(Theme.scroll(returPemasokTable), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton terima = Theme.primary("Pengganti sudah diterima");
        terima.addActionListener(e -> terimaPengganti());
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        actions.add(terima);
        actions.add(refresh);
        JLabel hint = new JLabel("Barang cacat tidak menambah stok. Stok bertambah setelah pengganti dari pemasok diterima.");
        hint.setFont(Theme.FONT_SMALL);
        hint.setForeground(Theme.MUTED);
        actions.add(hint);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildPendingTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        Theme.styleTable(pendingTable);
        Ui.formatColumns(pendingTable, 120, 220, 100, 100, 100, 130);
        panel.add(Theme.scroll(pendingTable), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton setujui = Theme.primary("Setujui");
        setujui.addActionListener(e -> setujui());
        JButton tolak = Theme.danger("Tolak");
        tolak.addActionListener(e -> tolak());
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        actions.add(setujui);
        actions.add(tolak);
        actions.add(refresh);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildBayarTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        Theme.styleTable(bayarTable);
        Ui.formatColumns(bayarTable, 120, 220, 100, 100, 100, 130);
        panel.add(Theme.scroll(bayarTable), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton bayar = Theme.primary("Catat pembayaran");
        bayar.addActionListener(e -> bayar());
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        actions.add(bayar);
        actions.add(refresh);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private void buatPesanan() {
        PesananDialog dialog = new PesananDialog(SwingUtilities.getWindowAncestor(this), ctx, session);
        dialog.setVisible(true);
        if (dialog.isTersimpan()) {
            refreshData();
        }
    }

    private void terimaBarang() {
        if (pesananData.isEmpty()) {
            Ui.error(this, "Belum ada pesanan pembelian.");
            return;
        }
        PenerimaanDialog dialog = new PenerimaanDialog(SwingUtilities.getWindowAncestor(this), ctx, session);
        dialog.setVisible(true);
        if (dialog.isTersimpan()) {
            refreshData();
        }
    }

    private void bayar() {
        PembayaranPemasokDialog dialog = new PembayaranPemasokDialog(SwingUtilities.getWindowAncestor(this), ctx, session);
        dialog.setVisible(true);
        if (dialog.isTersimpan()) {
            refreshData();
        }
    }

    private PenerimaanBarang dipilihPending() {
        int row = pendingTable.getSelectedRow();
        if (row < 0 || row >= pendingData.size()) {
            Ui.error(this, "Pilih penerimaan terlebih dahulu.");
            return null;
        }
        return pendingData.get(row);
    }

    private void setujui() {
        PenerimaanBarang pb = dipilihPending();
        if (pb == null) {
            return;
        }
        if (!Ui.konfirmasi(this, "Setujui penerimaan " + pb.getNomor()
                + "? Stok barang baik akan ditambahkan dan barang rusak masuk daftar retur pemasok.")) {
            return;
        }
        try {
            ctx.procurementService.setujuiPenerimaan(session, pb.getId());
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void tolak() {
        PenerimaanBarang pb = dipilihPending();
        if (pb == null) {
            return;
        }
        if (!Ui.konfirmasi(this, "Tolak penerimaan " + pb.getNomor() + "?")) {
            return;
        }
        try {
            ctx.procurementService.tolakPenerimaan(session, pb.getId());
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private ReturPemasok dipilihReturPemasok() {
        int row = returPemasokTable.getSelectedRow();
        if (row < 0 || row >= returPemasokData.size()) {
            Ui.error(this, "Pilih retur ke pemasok terlebih dahulu.");
            return null;
        }
        return returPemasokData.get(row);
    }

    private void terimaPengganti() {
        ReturPemasok retur = dipilihReturPemasok();
        if (retur == null) {
            return;
        }
        if (retur.getStatus() == StatusReturPemasok.DITERIMA) {
            Ui.error(this, "Retur ini sudah diterima.");
            return;
        }
        if (!Ui.konfirmasi(this, "Tandai pengganti " + retur.getNamaBarang() + " x" + retur.getQty()
                + " sudah diterima dari pemasok? Stok akan bertambah.")) {
            return;
        }
        try {
            ctx.procurementService.terimaPengganti(session, retur.getId());
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    @Override
    public void refreshData() {
        try {
            lowStockData.clear();
            lowStockData.addAll(ctx.barangService.stokMenipis());
            lowStockModel.setRowCount(0);
            for (Barang b : lowStockData) {
                lowStockModel.addRow(new Object[]{b.getKode(), b.getNama(), b.getStok(),
                        b.getStokMinimum(), Math.max(1, b.getStokMinimum() - b.getStok())});
            }

            pesananData.clear();
            pesananData.addAll(ctx.procurementService.listPesanan());
            pesananModel.setRowCount(0);
            for (PesananPembelian p : pesananData) {
                pesananModel.addRow(new Object[]{p.getNomor(), p.getPemasokNama(),
                        TimeUtil.formatDateTime(p.getTanggal()), p.getStatus().name(), Money.rupiah(p.getTotal())});
            }

            penerimaanData.clear();
            penerimaanData.addAll(ctx.procurementService.listPenerimaan());
            penerimaanModel.setRowCount(0);
            for (PenerimaanBarang pb : penerimaanData) {
                penerimaanModel.addRow(row(pb));
            }

            pendingData.clear();
            pendingData.addAll(ctx.procurementService.listPenerimaanPending());
            pendingModel.setRowCount(0);
            for (PenerimaanBarang pb : pendingData) {
                pendingModel.addRow(row(pb));
            }

            returPemasokData.clear();
            returPemasokData.addAll(ctx.procurementService.listReturPemasok());
            returPemasokModel.setRowCount(0);
            for (ReturPemasok r : returPemasokData) {
                returPemasokModel.addRow(new Object[]{
                        r.getNomor(),
                        TimeUtil.formatDateTime(r.getWaktu()),
                        r.getPemasokNama(),
                        r.getPenerimaanNomor(),
                        r.getNamaBarang(),
                        r.getQty(),
                        Money.rupiah(r.getNilai()),
                        r.getStatus().name(),
                        r.getDiterimaOleh() == null ? "-" : r.getDiterimaOleh()
                });
            }

            bayarData.clear();
            for (PenerimaanBarang pb : penerimaanData) {
                if (pb.getStatus() == StatusPenerimaan.DISETUJUI) {
                    bayarData.add(pb);
                }
            }
            bayarModel.setRowCount(0);
            for (PenerimaanBarang pb : bayarData) {
                bayarModel.addRow(row(pb));
            }
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private Object[] row(PenerimaanBarang pb) {
        long nilai = 0;
        for (DetailPenerimaan d : pb.getDetails()) {
            nilai += d.getHargaBeli() * d.getQtyDiterima();
        }
        return new Object[]{pb.getNomor(), pb.getPemasokNama(), pb.getFaktur(),
                pb.getStatus().name(), Money.rupiah(nilai), TimeUtil.formatDateTime(pb.getTanggal())};
    }
}
