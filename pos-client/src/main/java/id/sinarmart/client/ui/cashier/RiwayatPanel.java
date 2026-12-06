package id.sinarmart.client.ui.cashier;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.dto.StrukData;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.ReceiptFormatter;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.model.Transaksi;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class RiwayatPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final DefaultTableModel model = Ui.model("Waktu", "Nomor", "Kasir", "Total", "Metode", "Status", "Sinkron");
    private final JTable table = new JTable(model);
    private final List<Transaksi> data = new ArrayList<>();

    public RiwayatPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new javax.swing.BoxLayout(texts, javax.swing.BoxLayout.Y_AXIS));
        texts.add(Theme.title("Riwayat Transaksi"));
        texts.add(Theme.subtitle("Lihat transaksi dan cetak ulang struk (ditandai SALINAN)."));
        heading.add(texts, BorderLayout.WEST);
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        heading.add(refresh, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);

        Theme.styleTable(table);
        Ui.formatColumns(table, 130, 150, 140, 100, 90, 80, 90);
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    lihat();
                }
            }
        });
        add(Theme.scroll(table), BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        footer.setOpaque(false);
        JButton lihat = Theme.secondary("Lihat detail");
        lihat.addActionListener(e -> lihat());
        JButton cetak = Theme.primary("Cetak ulang (SALINAN)");
        cetak.addActionListener(e -> cetakUlang());
        footer.add(lihat);
        footer.add(cetak);
        add(footer, BorderLayout.SOUTH);
        refreshData();
    }

    @Override
    public void refreshData() {
        try {
            data.clear();
            data.addAll(ctx.transaksiService.listRecent(100));
            model.setRowCount(0);
            for (Transaksi t : data) {
                String metode = t.getPembayaran() == null ? "-" : t.getPembayaran().getMetode().name();
                model.addRow(new Object[]{TimeUtil.formatDateTime(t.getWaktu()), t.getNomor(), t.getKasirNama(),
                        Money.rupiah(t.getTotal()), metode, t.getStatusBayar().name(), t.getSyncStatus().label()});
            }
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private Transaksi dipilih() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= data.size()) {
            Ui.error(this, "Pilih transaksi terlebih dahulu.");
            return null;
        }
        return data.get(row);
    }

    private void lihat() {
        Transaksi t = dipilih();
        if (t == null) {
            return;
        }
        try {
            Transaksi lengkap = ctx.transaksiService.findByNomor(t.getNomor());
            String content = ReceiptFormatter.render(ctx.strukService.buatData(lengkap));
            new StrukDialog(SwingUtilities.getWindowAncestor(this), "Detail " + t.getNomor(), content, null).setVisible(true);
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void cetakUlang() {
        Transaksi t = dipilih();
        if (t == null) {
            return;
        }
        try {
            Transaksi lengkap = ctx.transaksiService.findByNomor(t.getNomor());
            int salinan = hitungSalinan(t.getNomor()) + 1;
            Path path = ctx.strukService.simpan(lengkap, ctx.config.receiptDir(), true, salinan,
                    session.getPengguna().getNama());
            StrukData data = ctx.strukService.buatData(lengkap);
            data.salinan = true;
            data.salinanKe = salinan;
            data.waktuCetak = TimeUtil.formatDateTime(TimeUtil.now());
            String content = ReceiptFormatter.render(data);
            new StrukDialog(SwingUtilities.getWindowAncestor(this), "Salinan #" + salinan, content, path).setVisible(true);
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private int hitungSalinan(String nomor) {
        try (Stream<Path> files = Files.list(ctx.config.receiptDir())) {
            return (int) files.filter(p -> p.getFileName().toString().startsWith(nomor + "-SALINAN-")).count();
        } catch (Exception e) {
            return 0;
        }
    }
}
