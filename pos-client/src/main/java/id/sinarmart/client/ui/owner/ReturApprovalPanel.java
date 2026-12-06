package id.sinarmart.client.ui.owner;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.DetailRetur;
import id.sinarmart.core.model.Retur;
import id.sinarmart.core.model.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

public class ReturApprovalPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final DefaultTableModel model = Ui.model("Nomor", "Transaksi", "Kasir", "Waktu", "Refund", "Metode", "Alasan");
    private final JTable table = new JTable(model);
    private final List<Retur> data = new ArrayList<>();

    public ReturApprovalPanel(AppContext ctx, Session session) {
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
        texts.add(Theme.title("Persetujuan Retur"));
        texts.add(Theme.subtitle("Periksa alasan dan kondisi barang sebelum menyetujui refund."));
        heading.add(texts, BorderLayout.WEST);
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        heading.add(refresh, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);
        Theme.styleTable(table);
        Ui.formatColumns(table, 110, 130, 130, 120, 100, 90, 220);
        add(Theme.scroll(table), BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        footer.setOpaque(false);
        JButton detail = Theme.secondary("Lihat detail");
        detail.addActionListener(e -> detail());
        JButton setujui = Theme.primary("Setujui");
        setujui.addActionListener(e -> setujui());
        JButton tolak = Theme.danger("Tolak");
        tolak.addActionListener(e -> tolak());
        footer.add(detail);
        footer.add(setujui);
        footer.add(tolak);
        add(footer, BorderLayout.SOUTH);
        refreshData();
    }

    @Override
    public void refreshData() {
        try {
            data.clear();
            data.addAll(ctx.returService.listPending());
            model.setRowCount(0);
            for (Retur r : data) {
                model.addRow(new Object[]{r.getNomor(), r.getTrxNomor(), r.getKasirNama(),
                        TimeUtil.formatDateTime(r.getWaktu()), Money.rupiah(r.getTotalRefund()),
                        r.getMetodeRefund().name(), r.getAlasan()});
            }
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private Retur dipilih() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= data.size()) {
            Ui.error(this, "Pilih retur terlebih dahulu.");
            return null;
        }
        return data.get(row);
    }

    private void detail() {
        Retur r = dipilih();
        if (r == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Retur: ").append(r.getNomor()).append("\n");
        sb.append("Transaksi: ").append(r.getTrxNomor()).append("\n");
        sb.append("Kasir: ").append(r.getKasirNama()).append("\n");
        sb.append("Alasan: ").append(r.getAlasan()).append("\n");
        sb.append("Refund: ").append(Money.rupiah(r.getTotalRefund())).append("\n\n");
        for (DetailRetur d : r.getDetails()) {
            sb.append(d.getKodeBarang()).append("  ").append(d.getNamaBarang())
                    .append("  x").append(d.getQty())
                    .append("  ").append(d.getKondisi())
                    .append("  refund ").append(Money.rupiah(d.getRefund())).append("\n");
        }
        JTextArea area = new JTextArea(sb.toString());
        area.setEditable(false);
        area.setFont(Theme.FONT_MONO);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Detail Retur",
                JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(520, 380);
        dialog.setLocationRelativeTo(this);
        dialog.add(new javax.swing.JScrollPane(area));
        dialog.setVisible(true);
    }

    private void setujui() {
        Retur r = dipilih();
        if (r == null) {
            return;
        }
        if (!Ui.konfirmasi(this, "Setujui retur " + r.getNomor() + " dengan refund "
                + Money.rupiah(r.getTotalRefund()) + "?")) {
            return;
        }
        try {
            ctx.returService.setujui(session, r.getId());
            Ui.sukses(this, "Retur disetujui. Stok barang baik telah ditambahkan.");
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void tolak() {
        Retur r = dipilih();
        if (r == null) {
            return;
        }
        if (!Ui.konfirmasi(this, "Tolak retur " + r.getNomor() + "?")) {
            return;
        }
        try {
            ctx.returService.tolak(session, r.getId());
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }
}
