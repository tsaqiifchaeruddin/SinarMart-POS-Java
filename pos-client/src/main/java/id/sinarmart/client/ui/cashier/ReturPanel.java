package id.sinarmart.client.ui.cashier;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.model.KondisiBarang;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.DetailTransaksi;
import id.sinarmart.core.model.Retur;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.model.Transaksi;
import id.sinarmart.core.service.ReturService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

public class ReturPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final JTextField nomor = Theme.field(20);
    private final JComboBox<String> pilihTrx = new JComboBox<>();
    private final DefaultTableModel model = Ui.model("Kode", "Nama", "Qty", "Harga", "Subtotal");
    private final JTable table = new JTable(model);
    private final JLabel info = new JLabel("Pilih transaksi untuk melihat barang.");
    private Transaksi transaksi;

    public ReturPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(Theme.title("Retur Penjualan"));
        texts.add(Theme.subtitle("Retur membuat dokumen baru; transaksi asli tidak diubah."));
        heading.add(texts, BorderLayout.WEST);
        add(heading, BorderLayout.NORTH);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        search.setOpaque(false);
        search.add(new JLabel("Nomor transaksi"));
        search.add(nomor);
        JButton cari = Theme.secondary("Cari");
        cari.addActionListener(e -> muat(nomor.getText().trim()));
        search.add(cari);
        search.add(new JLabel("atau transaksi terbaru"));
        pilihTrx.setPreferredSize(new java.awt.Dimension(220, 30));
        pilihTrx.addActionListener(e -> {
            if (pilihTrx.getSelectedItem() != null) {
                muat((String) pilihTrx.getSelectedItem());
            }
        });
        search.add(pilihTrx);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        Theme.styleTable(table);
        Ui.formatColumns(table, 90, 250, 60, 100, 110);
        center.add(Theme.scroll(table), BorderLayout.CENTER);
        info.setFont(Theme.FONT_SMALL);
        info.setForeground(Theme.MUTED);
        center.add(info, BorderLayout.SOUTH);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        footer.setOpaque(false);
        JButton ajukan = Theme.primary("Ajukan retur");
        ajukan.addActionListener(e -> ajukan());
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        footer.add(ajukan);
        footer.add(refresh);

        JPanel main = new JPanel(new BorderLayout(0, 8));
        main.setOpaque(false);
        main.add(search, BorderLayout.NORTH);
        main.add(center, BorderLayout.CENTER);
        main.add(footer, BorderLayout.SOUTH);
        add(main, BorderLayout.CENTER);
        refreshData();
    }

    @Override
    public void refreshData() {
        try {
            pilihTrx.removeAllItems();
            for (Transaksi t : ctx.transaksiService.listRecent(40)) {
                pilihTrx.addItem(t.getNomor());
            }
            if (transaksi == null && pilihTrx.getItemCount() > 0) {
                muat(pilihTrx.getItemAt(0));
            }
        } catch (RuntimeException e) {
            info.setText(e.getMessage());
        }
    }

    private void muat(String nomorTrx) {
        if (nomorTrx == null || nomorTrx.isBlank()) {
            return;
        }
        try {
            transaksi = ctx.transaksiService.findByNomor(nomorTrx);
            nomor.setText(transaksi.getNomor());
            model.setRowCount(0);
            for (DetailTransaksi d : transaksi.getDetails()) {
                model.addRow(new Object[]{d.getKodeBarang(), d.getNamaBarang(), d.getQty(),
                        Money.format(d.getHargaJual()), Money.format(d.getSubtotal())});
            }
            info.setText("Tanggal " + TimeUtil.formatDateTime(transaksi.getWaktu())
                    + " • Total " + Money.rupiah(transaksi.getTotal())
                    + " • Pembayaran " + (transaksi.getPembayaran() == null ? "-" : transaksi.getPembayaran().getMetode().name()));
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void ajukan() {
        if (transaksi == null) {
            Ui.error(this, "Pilih transaksi terlebih dahulu.");
            return;
        }
        ReturDialog dialog = new ReturDialog(SwingUtilities.getWindowAncestor(this), transaksi.getDetails());
        dialog.setVisible(true);
        List<ReturService.ReturLine> lines = dialog.getHasil();
        if (lines == null || lines.isEmpty()) {
            return;
        }
        try {
            Retur retur = ctx.returService.ajukan(session, transaksi.getNomor(), lines, dialog.getAlasan());
            Ui.info(this, "Retur " + retur.getNomor() + " diajukan.\nRefund " + Money.rupiah(retur.getTotalRefund())
                    + "\nMenunggu persetujuan Pemilik.");
            transaksi = null;
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }
}
