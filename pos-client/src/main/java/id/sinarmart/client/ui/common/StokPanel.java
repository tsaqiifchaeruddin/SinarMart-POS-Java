package id.sinarmart.client.ui.common;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

public class StokPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final JTextField cari = Theme.field(20);
    private final JCheckBox hanyaMenipis = new JCheckBox("Hanya stok menipis/habis");
    private final DefaultTableModel model = Ui.model("Kode", "Nama", "Kategori", "Stok", "Minimum", "Status");
    private final JTable table = new JTable(model);
    private final List<Barang> data = new ArrayList<>();

    public StokPanel(AppContext ctx, Session session) {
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
        texts.add(Theme.title("Stok Barang"));
        texts.add(Theme.subtitle("Barang dengan stok di bawah minimum diberi peringatan."));
        heading.add(texts, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        hanyaMenipis.setOpaque(false);
        hanyaMenipis.setFont(Theme.FONT);
        hanyaMenipis.addActionListener(e -> refreshData());
        cari.addActionListener(e -> refreshData());
        JButton cariButton = Theme.secondary("Cari");
        cariButton.addActionListener(e -> refreshData());
        actions.add(hanyaMenipis);
        actions.add(cari);
        actions.add(cariButton);
        heading.add(actions, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);

        Theme.styleTable(table);
        Ui.formatColumns(table, 90, 260, 130, 70, 80, 100);
        add(Theme.scroll(table), BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        footer.setOpaque(false);
        JButton sesuaikan = Theme.primary("Sesuaikan stok");
        sesuaikan.addActionListener(e -> sesuaikan());
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        footer.add(sesuaikan);
        footer.add(refresh);
        add(footer, BorderLayout.SOUTH);
        refreshData();
    }

    private void sesuaikan() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= data.size()) {
            Ui.error(this, "Pilih barang terlebih dahulu.");
            return;
        }
        Barang barang = data.get(row);
        String jumlah = JOptionPane.showInputDialog(this,
                "Stok baru untuk " + barang.getNama() + " (sekarang " + barang.getStok() + "):",
                "Penyesuaian Stok", JOptionPane.QUESTION_MESSAGE);
        if (jumlah == null) {
            return;
        }
        String alasan = JOptionPane.showInputDialog(this, "Alasan penyesuaian:", "Penyesuaian Stok",
                JOptionPane.QUESTION_MESSAGE);
        if (alasan == null || alasan.isBlank()) {
            Ui.error(this, "Alasan penyesuaian wajib diisi.");
            return;
        }
        try {
            ctx.barangService.sesuaikanStok(session, barang.getId(), Integer.parseInt(jumlah.trim()), alasan);
            refreshData();
        } catch (NumberFormatException e) {
            Ui.error(this, "Stok harus berupa angka bulat.");
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    @Override
    public void refreshData() {
        try {
            data.clear();
            data.addAll(hanyaMenipis.isSelected() ? ctx.barangService.stokMenipis()
                    : ctx.barangService.search(cari.getText().trim(), true));
            if (hanyaMenipis.isSelected() && !cari.getText().isBlank()) {
                String keyword = cari.getText().trim().toLowerCase();
                data.removeIf(b -> !b.getNama().toLowerCase().contains(keyword)
                        && !b.getKode().toLowerCase().contains(keyword));
            }
            model.setRowCount(0);
            for (Barang b : data) {
                model.addRow(new Object[]{b.getKode(), b.getNama(), b.getKategoriNama(), b.getStok(),
                        b.getStokMinimum(), b.statusStok().name()});
            }
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }
}
