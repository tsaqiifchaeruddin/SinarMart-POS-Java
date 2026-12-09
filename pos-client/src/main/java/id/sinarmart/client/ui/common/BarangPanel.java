package id.sinarmart.client.ui.common;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.model.Role;
import id.sinarmart.common.model.StatusBarang;
import id.sinarmart.common.util.Money;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

public class BarangPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final JTextField cari = Theme.field(24);
    private final JCheckBox tampilNonaktif = new JCheckBox("Tampilkan nonaktif");
    private final DefaultTableModel model = Ui.model("Kode", "Nama", "Kategori", "Beli", "Jual", "Stok", "Min", "Status", "Aktif");
    private final JTable table = new JTable(model);
    private final List<Barang> data = new ArrayList<>();

    public BarangPanel(AppContext ctx, Session session) {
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
        texts.add(Theme.title("Master Barang"));
        texts.add(Theme.subtitle("Kelola data barang, harga, dan status stok."));
        heading.add(texts, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        tampilNonaktif.setOpaque(false);
        tampilNonaktif.setFont(Theme.FONT);
        tampilNonaktif.addActionListener(e -> refreshData());
        cari.addActionListener(e -> refreshData());
        JButton cariButton = Theme.secondary("Cari");
        cariButton.addActionListener(e -> refreshData());
        JButton tambah = Theme.primary("+ Tambah");
        tambah.addActionListener(e -> tambah());
        actions.add(tampilNonaktif);
        actions.add(cari);
        actions.add(cariButton);
        actions.add(tambah);
        heading.add(actions, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);

        Theme.styleTable(table);
        Ui.formatColumns(table, 90, 220, 120, 90, 90, 60, 50, 80, 60);
        table.getColumnModel().getColumn(7).setCellRenderer(new StatusRenderer());
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    ubah();
                }
            }
        });
        add(Theme.scroll(table), BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        footer.setOpaque(false);
        JButton ubah = Theme.secondary("Ubah");
        ubah.addActionListener(e -> ubah());
        JButton aktif = Theme.secondary("Aktif / Nonaktif");
        aktif.addActionListener(e -> toggleAktif());
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        footer.add(ubah);
        if (session.getPengguna().getRole() == Role.PEMILIK) {
            JButton harga = Theme.secondary("Ubah Harga");
            harga.addActionListener(e -> ubahHarga());
            footer.add(harga);
        }
        footer.add(aktif);
        footer.add(refresh);
        add(footer, BorderLayout.SOUTH);
        refreshData();
    }

    private void tambah() {
        BarangDialog dialog = new BarangDialog(javax.swing.SwingUtilities.getWindowAncestor(this), ctx, session, null);
        dialog.setVisible(true);
        if (dialog.isTersimpan()) {
            refreshData();
        }
    }

    private void ubah() {
        Barang barang = dipilih();
        if (barang == null) {
            Ui.error(this, "Pilih barang terlebih dahulu.");
            return;
        }
        BarangDialog dialog = new BarangDialog(javax.swing.SwingUtilities.getWindowAncestor(this), ctx, session, barang);
        dialog.setVisible(true);
        if (dialog.isTersimpan()) {
            refreshData();
        }
    }

    private void ubahHarga() {
        Barang barang = dipilih();
        if (barang == null) {
            Ui.error(this, "Pilih barang terlebih dahulu.");
            return;
        }
        UbahHargaDialog dialog = new UbahHargaDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this), ctx, session, barang);
        dialog.setVisible(true);
        // Muat ulang juga saat batal agar perubahan sementara pada objek tidak tampil.
        refreshData();
    }

    private void toggleAktif() {
        Barang barang = dipilih();
        if (barang == null) {
            Ui.error(this, "Pilih barang terlebih dahulu.");
            return;
        }
        if (!Ui.konfirmasi(this, (barang.isAktif() ? "Nonaktifkan " : "Aktifkan ") + barang.getNama() + "?")) {
            return;
        }
        try {
            ctx.barangService.setAktif(session, barang.getId(), !barang.isAktif());
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private Barang dipilih() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= data.size()) {
            return null;
        }
        return data.get(row);
    }

    @Override
    public void refreshData() {
        try {
            data.clear();
            data.addAll(tampilNonaktif.isSelected()
                    ? ctx.barangService.search(cari.getText().trim(), false)
                    : ctx.barangService.search(cari.getText().trim(), true));
            model.setRowCount(0);
            for (Barang b : data) {
                model.addRow(new Object[]{b.getKode(), b.getNama(), b.getKategoriNama(),
                        Money.format(b.getHargaBeli()), Money.format(b.getHargaJual()), b.getStok(),
                        b.getStokMinimum(), b.statusStok().name(), b.isAktif() ? "Ya" : "Tidak"});
            }
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private static class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String status = String.valueOf(value);
            if (!isSelected) {
                c.setForeground(switch (status) {
                    case "HABIS" -> Theme.DANGER;
                    case "MENIPIS" -> Theme.WARNING;
                    default -> Theme.SUCCESS;
                });
                c.setFont(Theme.FONT_BOLD);
            }
            return c;
        }
    }
}
