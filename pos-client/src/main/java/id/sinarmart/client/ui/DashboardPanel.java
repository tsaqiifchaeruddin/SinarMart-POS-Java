package id.sinarmart.client.ui;

import id.sinarmart.client.AppContext;
import id.sinarmart.common.model.Role;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.Retur;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.model.Shift;
import id.sinarmart.core.model.Transaksi;
import id.sinarmart.core.service.ReportService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

public class DashboardPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final JPanel metrics = new JPanel(new GridLayout(1, 4, 12, 0));
    private final DefaultTableModel model = Ui.model("Waktu", "Nomor", "Kasir", "Total", "Metode", "Sinkron");
    private final JLabel subtitle = new JLabel();
    private final JTable table = new JTable(model);

    public DashboardPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        JLabel title = Theme.title(session.getPengguna().dashboardTitle());
        subtitle.setFont(Theme.FONT_SUBTITLE);
        subtitle.setForeground(Theme.MUTED);
        texts.add(title);
        texts.add(subtitle);
        heading.add(texts, BorderLayout.WEST);
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        heading.add(refresh, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);

        metrics.setOpaque(false);
        add(metrics, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 10));
        bottom.setOpaque(false);
        JLabel tableTitle = new JLabel("Transaksi terakhir");
        tableTitle.setFont(Theme.FONT_BOLD.deriveFont(15f));
        bottom.add(tableTitle, BorderLayout.NORTH);
        Theme.styleTable(table);
        Ui.formatColumns(table, 120, 150, 150, 110, 100, 100);
        bottom.add(Theme.scroll(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        bottom.setPreferredSize(new java.awt.Dimension(0, 250));
        refreshData();
    }

    @Override
    public void refreshData() {
        subtitle.setText("Ringkasan " + TimeUtil.formatDate(TimeUtil.today()));
        metrics.removeAll();
        try {
            ReportService.Laporan laporan = ctx.reportService.hariIni();
            metrics.add(metric("Penjualan hari ini", Money.rupiah(laporan.penjualan.total), Theme.PRIMARY));
            metrics.add(metric("Transaksi", String.valueOf(laporan.penjualan.jumlahTransaksi), Theme.INFO));
            if (session.getPengguna().getRole() == Role.PEMILIK) {
                metrics.add(metric("Laba kotor", Money.rupiah(laporan.penjualan.labaKotor), Theme.ACCENT));
            } else if (session.getPengguna().getRole() == Role.KASIR) {
                metrics.add(metric("Kas tunai", Money.rupiah(laporan.penjualan.tunai), Theme.SUCCESS));
            } else {
                metrics.add(metric("Stok menipis", String.valueOf(laporan.stokMenipis.size()), Theme.WARNING));
            }
            List<Retur> pendingRetur = ctx.returService.listPending();
            metrics.add(metric("Retur menunggu", String.valueOf(pendingRetur.size()), Theme.DANGER));
            metrics.revalidate();
            metrics.repaint();

            model.setRowCount(0);
            List<Transaksi> list = ctx.transaksiService.listRecent(12);
            for (Transaksi t : list) {
                String metode = t.getPembayaran() == null ? "-" : t.getPembayaran().getMetode().name();
                model.addRow(new Object[]{TimeUtil.formatDateTime(t.getWaktu()), t.getNomor(),
                        t.getKasirNama(), Money.rupiah(t.getTotal()), metode, t.getSyncStatus().label()});
            }
        } catch (RuntimeException e) {
            metrics.removeAll();
            metrics.add(metric("Status", "Gagal memuat", Theme.DANGER));
            metrics.revalidate();
            metrics.repaint();
        }
    }

    private JPanel metric(String title, String value, Color color) {
        JPanel card = Theme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(Theme.FONT_SMALL);
        t.setForeground(Theme.MUTED);
        JLabel v = new JLabel(value);
        v.setFont(new Font("Segoe UI", Font.BOLD, 22));
        v.setForeground(color);
        card.add(t);
        card.add(Box.createVerticalStrut(8));
        card.add(v);
        return card;
    }
}
