package id.sinarmart.client.ui.common;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.util.Money;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.Pemasok;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.service.ProcurementService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

public class PesananDialog extends JDialog {
    private final AppContext ctx;
    private final Session session;
    private final JComboBox<Pemasok> pemasok = new JComboBox<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Kode", "Barang", "Stok", "Harga beli", "Qty pesan"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 4;
        }
    };
    private final JTable table = new JTable(model);
    private final List<Barang> barangList = new ArrayList<>();
    private boolean tersimpan;

    public PesananDialog(java.awt.Window owner, AppContext ctx, Session session) {
        super(owner, "Buat Pesanan Pembelian", ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.session = session;
        setSize(780, 560);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        add(buildTop(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        isiBarang();
    }

    private JPanel buildTop() {
        JPanel top = new JPanel(new GridLayout(2, 1, 4, 6));
        top.setBackground(Color.WHITE);
        top.setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.add(new JLabel("Pemasok"));
        for (Pemasok p : ctx.barangService.pemasok()) {
            pemasok.addItem(p);
        }
        row.add(pemasok);
        top.add(row);
        JLabel hint = new JLabel("Isi qty pesan pada baris yang dibutuhkan. Qty 0 diabaikan.");
        hint.setFont(Theme.FONT_SMALL);
        hint.setForeground(Theme.MUTED);
        top.add(hint);
        return top;
    }

    private JPanel buildTable() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
        Theme.styleTable(table);
        Ui.formatColumns(table, 80, 260, 60, 100, 80);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(Color.WHITE);
        JButton batal = Theme.secondary("Batal");
        batal.addActionListener(e -> dispose());
        JButton simpan = Theme.primary("Buat pesanan");
        simpan.addActionListener(e -> simpan());
        footer.add(batal);
        footer.add(simpan);
        return footer;
    }

    private void isiBarang() {
        model.setRowCount(0);
        barangList.clear();
        for (Barang b : ctx.barangService.list(true)) {
            barangList.add(b);
            int saran = Math.max(0, b.getStokMinimum() - b.getStok());
            model.addRow(new Object[]{b.getKode(), b.getNama(), b.getStok(),
                    Money.format(b.getHargaBeli()), saran});
        }
    }

    private void simpan() {
        try {
            if (table.isEditing()) {
                table.getCellEditor().stopCellEditing();
            }
            Pemasok p = (Pemasok) pemasok.getSelectedItem();
            if (p == null) {
                Ui.error(this, "Pemasok belum tersedia.");
                return;
            }
            List<ProcurementService.OrderLine> lines = new ArrayList<>();
            for (int i = 0; i < barangList.size(); i++) {
                int qty = Integer.parseInt(String.valueOf(model.getValueAt(i, 4)).trim());
                if (qty > 0) {
                    lines.add(new ProcurementService.OrderLine(barangList.get(i).getId(), qty));
                }
            }
            if (lines.isEmpty()) {
                Ui.error(this, "Isi minimal satu qty pesanan.");
                return;
            }
            ctx.procurementService.buatPesanan(session, p.getId(), lines);
            tersimpan = true;
            dispose();
        } catch (NumberFormatException e) {
            Ui.error(this, "Qty pesanan harus berupa angka.");
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    public boolean isTersimpan() {
        return tersimpan;
    }
}
