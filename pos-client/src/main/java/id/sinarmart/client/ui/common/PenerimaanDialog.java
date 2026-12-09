package id.sinarmart.client.ui.common;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.util.Money;
import id.sinarmart.core.model.DetailPesanan;
import id.sinarmart.core.model.PesananPembelian;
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
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

public class PenerimaanDialog extends JDialog {
    private final AppContext ctx;
    private final Session session;
    private final JComboBox<PesananPembelian> pesanan = new JComboBox<>();
    private final JTextField faktur = Theme.field(16);
    private final JTextField catatan = Theme.field(24);
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Kode", "Barang", "Qty pesan", "Qty faktur", "Baik", "Rusak", "Harga beli"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return column >= 3 && column <= 6;
        }
    };
    private final JTable table = new JTable(model);
    private final List<DetailPesanan> detailList = new ArrayList<>();
    private PesananPembelian selected;
    private boolean tersimpan;

    public PenerimaanDialog(java.awt.Window owner, AppContext ctx, Session session) {
        super(owner, "Terima Barang dari Pemasok", ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.session = session;
        setSize(860, 560);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        add(buildTop(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        isiPesanan();
    }

    private JPanel buildTop() {
        JPanel top = new JPanel(new GridLayout(3, 1, 4, 6));
        top.setBackground(Color.WHITE);
        top.setBorder(BorderFactory.createEmptyBorder(12, 16, 8, 16));
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row1.setOpaque(false);
        row1.add(new JLabel("Pesanan pembelian"));
        for (PesananPembelian p : ctx.procurementService.listPesanan()) {
            if (p.getStatus() != id.sinarmart.common.model.StatusPesanan.SELESAI
                    && p.getStatus() != id.sinarmart.common.model.StatusPesanan.DIBATALKAN) {
                pesanan.addItem(p);
            }
        }
        pesanan.addActionListener(e -> muatPesanan());
        row1.add(pesanan);
        top.add(row1);
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row2.setOpaque(false);
        row2.add(new JLabel("No. faktur pemasok *"));
        row2.add(faktur);
        row2.add(new JLabel("Catatan"));
        row2.add(catatan);
        top.add(row2);
        JLabel hint = new JLabel("Barang rusak tidak menambah stok dan otomatis masuk daftar Retur ke Pemasok. Kekurangan qty menunggu persetujuan Pemilik.");
        hint.setFont(Theme.FONT_SMALL);
        hint.setForeground(Theme.MUTED);
        top.add(hint);
        return top;
    }

    private JPanel buildTable() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
        Theme.styleTable(table);
        Ui.formatColumns(table, 80, 240, 70, 80, 60, 60, 100);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        footer.setBackground(Color.WHITE);
        JButton batal = Theme.secondary("Batal");
        batal.addActionListener(e -> dispose());
        JButton simpan = Theme.primary("Simpan penerimaan");
        simpan.addActionListener(e -> simpan());
        footer.add(batal);
        footer.add(simpan);
        return footer;
    }

    private void isiPesanan() {
        if (pesanan.getItemCount() > 0) {
            pesanan.setSelectedIndex(0);
            muatPesanan();
        }
    }

    private void muatPesanan() {
        selected = (PesananPembelian) pesanan.getSelectedItem();
        model.setRowCount(0);
        detailList.clear();
        if (selected == null) {
            return;
        }
        for (DetailPesanan d : selected.getDetails()) {
            detailList.add(d);
            model.addRow(new Object[]{d.getKodeBarang(), d.getNamaBarang(), d.getQty(),
                    d.getQty(), d.getQty(), 0, Money.format(d.getHargaBeli())});
        }
    }

    private void simpan() {
        try {
            if (table.isEditing()) {
                table.getCellEditor().stopCellEditing();
            }
            if (selected == null) {
                Ui.error(this, "Pilih pesanan pembelian.");
                return;
            }
            if (faktur.getText().isBlank()) {
                Ui.error(this, "Nomor faktur pemasok wajib diisi.");
                return;
            }
            List<ProcurementService.ReceiveLine> lines = new ArrayList<>();
            for (int i = 0; i < detailList.size(); i++) {
                DetailPesanan d = detailList.get(i);
                int qtyFaktur = Integer.parseInt(String.valueOf(model.getValueAt(i, 3)).trim());
                int baik = Integer.parseInt(String.valueOf(model.getValueAt(i, 4)).trim());
                int rusak = Integer.parseInt(String.valueOf(model.getValueAt(i, 5)).trim());
                long harga = Ui.uang(String.valueOf(model.getValueAt(i, 6)));
                if (qtyFaktur > 0 || baik > 0 || rusak > 0) {
                    lines.add(new ProcurementService.ReceiveLine(d.getBarangId(), qtyFaktur, baik, rusak, harga));
                }
            }
            if (lines.isEmpty()) {
                Ui.error(this, "Isi minimal satu baris penerimaan.");
                return;
            }
            var hasil = ctx.procurementService.terimaBarang(session, selected.getId(), selected.getPemasokId(),
                    faktur.getText().trim(), lines, catatan.getText().trim());
            tersimpan = true;
            dispose();
            Ui.info(null, "Penerimaan " + hasil.getNomor() + " disimpan dengan status " + hasil.getStatus().name() + ".");
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    public boolean isTersimpan() {
        return tersimpan;
    }
}
