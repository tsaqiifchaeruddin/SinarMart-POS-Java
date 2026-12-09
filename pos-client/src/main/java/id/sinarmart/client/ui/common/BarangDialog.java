package id.sinarmart.client.ui.common;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.util.Money;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.Kategori;
import id.sinarmart.core.model.Session;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class BarangDialog extends JDialog {
    private final AppContext ctx;
    private final Session session;
    private final Barang barang;
    private final JTextField kode = Theme.field(14);
    private final JTextField barcode = Theme.field(14);
    private final JTextField nama = Theme.field(24);
    private final JComboBox<Kategori> kategori = new JComboBox<>();
    private final JTextField satuan = Theme.field(10);
    private final JTextField hargaBeli = Theme.field(12);
    private final JTextField hargaJual = Theme.field(12);
    private final JTextField stok = Theme.field(8);
    private final JTextField stokMinimum = Theme.field(8);
    private final JCheckBox aktif = new JCheckBox("Barang aktif dijual");
    private boolean tersimpan;

    public BarangDialog(java.awt.Window owner, AppContext ctx, Session session, Barang barang) {
        super(owner, barang == null ? "Tambah Barang" : "Ubah Barang", ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.session = session;
        this.barang = barang == null ? new Barang() : barang;
        setSize(520, 620);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        add(buildForm(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        isiData();
    }

    private JPanel buildForm() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(Color.WHITE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(18, 22, 8, 22));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        int y = 0;
        addRow(wrapper, gbc, y++, "Kode barang *", kode);
        addRow(wrapper, gbc, y++, "Barcode", barcode);
        addRow(wrapper, gbc, y++, "Nama barang *", nama);
        addRow(wrapper, gbc, y++, "Kategori", kategori);
        addRow(wrapper, gbc, y++, "Satuan", satuan);
        addRow(wrapper, gbc, y++, "Harga beli *", hargaBeli);
        addRow(wrapper, gbc, y++, "Harga jual *", hargaJual);
        addRow(wrapper, gbc, y++, "Stok awal", stok);
        addRow(wrapper, gbc, y++, "Stok minimum", stokMinimum);
        gbc.gridx = 0;
        gbc.gridy = y;
        gbc.gridwidth = 2;
        aktif.setOpaque(false);
        aktif.setFont(Theme.FONT);
        wrapper.add(aktif, gbc);
        gbc.gridy = y + 1;
        JLabel info = new JLabel("<html>Admin Gudang wajib harga jual &gt; harga beli.<br>"
                + "Pemilik boleh harga jual di bawah harga beli dengan alasan.<br>"
                + "Barcode opsional, tetapi jika diisi harus unik untuk satu barang.</html>");
        info.setFont(Theme.FONT_SMALL);
        info.setForeground(Theme.MUTED);
        wrapper.add(info, gbc);
        for (Kategori k : ctx.barangService.kategori()) {
            kategori.addItem(k);
        }
        return wrapper;
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int y, String label, Component field) {
        gbc.gridx = 0;
        gbc.gridy = y;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        JLabel l = new JLabel(label);
        l.setFont(Theme.FONT_BOLD);
        panel.add(l, gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        panel.add(field, gbc);
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createEmptyBorder(8, 18, 14, 18));
        JButton batal = Theme.secondary("Batal");
        batal.addActionListener(e -> dispose());
        JButton simpan = Theme.primary("Simpan");
        simpan.addActionListener(e -> simpan());
        footer.add(batal);
        footer.add(simpan);
        return footer;
    }

    private void isiData() {
        if (barang.getId() > 0) {
            kode.setText(barang.getKode());
            barcode.setText(barang.getBarcode());
            nama.setText(barang.getNama());
            satuan.setText(barang.getSatuan());
            hargaBeli.setText(Money.format(barang.getHargaBeli()));
            hargaJual.setText(Money.format(barang.getHargaJual()));
            stok.setText(String.valueOf(barang.getStok()));
            stokMinimum.setText(String.valueOf(barang.getStokMinimum()));
            aktif.setSelected(barang.isAktif());
            stok.setEnabled(false);
            stok.setToolTipText("Gunakan menu Stok untuk penyesuaian stok agar tercatat.");
            for (int i = 0; i < kategori.getItemCount(); i++) {
                if (kategori.getItemAt(i).getId() == barang.getKategoriId()) {
                    kategori.setSelectedIndex(i);
                    break;
                }
            }
        } else {
            stok.setText("0");
            stokMinimum.setText("5");
            aktif.setSelected(true);
        }
    }

    private void simpan() {
        try {
            barang.setKode(kode.getText().trim());
            barang.setBarcode(barcode.getText().trim());
            barang.setNama(nama.getText().trim());
            barang.setSatuan(satuan.getText().trim());
            barang.setHargaBeli(Ui.uang(hargaBeli.getText()));
            barang.setHargaJual(Ui.uang(hargaJual.getText()));
            if (barang.getId() == 0) {
                barang.setStok(Integer.parseInt(stok.getText().trim()));
            }
            barang.setStokMinimum(Integer.parseInt(stokMinimum.getText().trim()));
            barang.setAktif(aktif.isSelected());
            Kategori k = (Kategori) kategori.getSelectedItem();
            barang.setKategoriId(k == null ? 0 : k.getId());
            String alasan = null;
            if (session.getPengguna().getRole() == id.sinarmart.common.model.Role.PEMILIK
                    && barang.getHargaJual() < barang.getHargaBeli()) {
                alasan = JOptionPane.showInputDialog(this,
                        "Harga jual di bawah harga beli. Alasan Pemilik:", "Persetujuan Harga",
                        JOptionPane.WARNING_MESSAGE);
                if (alasan == null || alasan.isBlank()) {
                    return;
                }
            }
            ctx.barangService.simpan(session, barang, alasan);
            tersimpan = true;
            dispose();
        } catch (NumberFormatException e) {
            Ui.error(this, "Stok harus berupa angka bulat.");
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    public boolean isTersimpan() {
        return tersimpan;
    }
}
