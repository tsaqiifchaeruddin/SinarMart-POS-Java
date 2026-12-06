package id.sinarmart.client.ui.owner;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.Transaksi;
import id.sinarmart.core.service.ReportService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class LaporanPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final JTextField mulai = Theme.field(10);
    private final JTextField selesai = Theme.field(10);
    private final JPanel metrics = new JPanel(new GridLayout(1, 5, 10, 0));
    private final DefaultTableModel produkModel = Ui.model("Kode", "Produk", "Qty", "Penjualan");
    private final DefaultTableModel transaksiModel = Ui.model("Waktu", "Nomor", "Kasir", "Total", "Tunai", "Non-tunai");
    private final DefaultTableModel stokModel = Ui.model("Kode", "Barang", "Stok", "Minimum", "Status");
    private ReportService.Laporan laporan;

    public LaporanPanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(Theme.title("Laporan Penjualan"));
        texts.add(Theme.subtitle("Ringkasan penjualan, laba kotor, produk terlaris, dan kondisi stok."));
        heading.add(texts, BorderLayout.WEST);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        filters.setOpaque(false);
        mulai.setText(TimeUtil.formatDate(TimeUtil.today()));
        selesai.setText(TimeUtil.formatDate(TimeUtil.today()));
        JButton muat = Theme.primary("Tampilkan");
        muat.addActionListener(e -> refreshData());
        JButton ekspor = Theme.secondary("Ekspor CSV");
        ekspor.addActionListener(e -> ekspor());
        filters.add(new JLabel("Dari"));
        filters.add(mulai);
        filters.add(new JLabel("s.d."));
        filters.add(selesai);
        filters.add(muat);
        filters.add(ekspor);
        heading.add(filters, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);

        metrics.setOpaque(false);
        add(metrics, BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        JTable produk = new JTable(produkModel);
        JTable transaksi = new JTable(transaksiModel);
        JTable stok = new JTable(stokModel);
        Theme.styleTable(produk);
        Theme.styleTable(transaksi);
        Theme.styleTable(stok);
        Ui.formatColumns(produk, 90, 250, 70, 120);
        Ui.formatColumns(transaksi, 130, 140, 140, 100, 100, 100);
        Ui.formatColumns(stok, 90, 250, 70, 80, 90);
        tabs.addTab("Produk Terlaris", Theme.scroll(produk));
        tabs.addTab("Transaksi", Theme.scroll(transaksi));
        tabs.addTab("Stok Menipis", Theme.scroll(stok));
        add(tabs, BorderLayout.SOUTH);
        tabs.setPreferredSize(new java.awt.Dimension(0, 280));
        refreshData();
    }

    @Override
    public void refreshData() {
        try {
            LocalDate dari = LocalDate.parse(mulai.getText().trim(), TimeUtil.DATE);
            LocalDate sampai = LocalDate.parse(selesai.getText().trim(), TimeUtil.DATE);
            if (sampai.isBefore(dari)) {
                throw new IllegalArgumentException("Tanggal selesai tidak boleh sebelum tanggal mulai.");
            }
            laporan = ctx.reportService.laporan(dari, sampai);
            metrics.removeAll();
            metrics.add(metric("Penjualan", Money.rupiah(laporan.penjualan.total), Theme.PRIMARY));
            metrics.add(metric("Transaksi", String.valueOf(laporan.penjualan.jumlahTransaksi), Theme.INFO));
            metrics.add(metric("Laba kotor", Money.rupiah(laporan.penjualan.labaKotor), Theme.SUCCESS));
            metrics.add(metric("Refund", Money.rupiah(laporan.refund), Theme.DANGER));
            metrics.add(metric("Penjualan bersih", Money.rupiah(laporan.penjualanBersih), Theme.ACCENT));
            metrics.revalidate();
            metrics.repaint();

            produkModel.setRowCount(0);
            for (TransaksiRepositoryRow row : laporan.produkTerlaris.stream()
                    .map(p -> new TransaksiRepositoryRow(p.kode(), p.nama(), p.qty(), p.total())).toList()) {
                produkModel.addRow(new Object[]{row.kode, row.nama, row.qty, Money.format(row.total)});
            }
            transaksiModel.setRowCount(0);
            for (Transaksi t : laporan.transaksi) {
                long tunai = t.getPembayaran() != null && t.getPembayaran().getMetode() == id.sinarmart.common.model.MetodePembayaran.TUNAI
                        ? t.getTotal() : 0;
                transaksiModel.addRow(new Object[]{TimeUtil.formatDateTime(t.getWaktu()), t.getNomor(),
                        t.getKasirNama(), Money.format(t.getTotal()), Money.format(tunai),
                        Money.format(t.getTotal() - tunai)});
            }
            stokModel.setRowCount(0);
            for (Barang b : laporan.stokMenipis) {
                stokModel.addRow(new Object[]{b.getKode(), b.getNama(), b.getStok(), b.getStokMinimum(),
                        b.statusStok().name()});
            }
        } catch (DateTimeParseException e) {
            Ui.error(this, "Format tanggal harus dd/MM/yyyy.");
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private JPanel metric(String title, String value, Color color) {
        JPanel card = Theme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(Theme.FONT_SMALL);
        t.setForeground(Theme.MUTED);
        JLabel v = new JLabel(value);
        v.setFont(new Font("Segoe UI", Font.BOLD, 18));
        v.setForeground(color);
        card.add(t);
        card.add(Box.createVerticalStrut(5));
        card.add(v);
        return card;
    }

    private void ekspor() {
        if (laporan == null) {
            Ui.error(this, "Tampilkan laporan terlebih dahulu.");
            return;
        }
        try {
            Path path = ctx.config.dataDir().resolve("laporan-" + TimeUtil.TOKEN_DATE.format(laporan.mulai)
                    + "-" + TimeUtil.TOKEN_DATE.format(laporan.selesai) + ".csv");
            StringBuilder sb = new StringBuilder("Nomor;Waktu;Kasir;Total;Status;Sinkron\n");
            for (Transaksi t : laporan.transaksi) {
                sb.append(t.getNomor()).append(';')
                        .append(TimeUtil.formatDateTime(t.getWaktu())).append(';')
                        .append(t.getKasirNama()).append(';')
                        .append(t.getTotal()).append(';')
                        .append(t.getStatusBayar()).append(';')
                        .append(t.getSyncStatus()).append('\n');
            }
            Files.writeString(path, sb.toString(), StandardCharsets.UTF_8);
            Ui.sukses(this, "Laporan diekspor ke " + path.toAbsolutePath());
        } catch (Exception e) {
            Ui.exception(this, e);
        }
    }

    private record TransaksiRepositoryRow(String kode, String nama, long qty, long total) {
    }
}
