package id.sinarmart.client.ui.common;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.model.Role;
import id.sinarmart.common.util.Money;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Dialog khusus Pemilik untuk mengubah harga beli dan harga jual barang. */
public class UbahHargaDialog extends JDialog {
    private final AppContext ctx;
    private final Session session;
    private final Barang barang;
    private final JTextField hargaBeli = Theme.field(14);
    private final JTextField hargaJual = Theme.field(14);
    private final JTextField alasan = Theme.field(30);
    private boolean tersimpan;

    public UbahHargaDialog(java.awt.Window owner, AppContext ctx, Session session, Barang barang) {
        super(owner, "Ubah Harga - " + barang.getKode(), ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.session = session;
        this.barang = barang;
        setSize(470, 330);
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

        JLabel nama = new JLabel(barang.getKode() + " - " + barang.getNama());
        nama.setFont(Theme.FONT_BOLD);
        gbc.gridx = 0;
        gbc.gridy = y++;
        gbc.gridwidth = 2;
        wrapper.add(nama, gbc);
        gbc.gridwidth = 1;

        addRow(wrapper, gbc, y++, "Harga beli *", hargaBeli);
        addRow(wrapper, gbc, y++, "Harga jual *", hargaJual);
        addRow(wrapper, gbc, y++, "Alasan (jika jual < beli)", alasan);

        gbc.gridx = 0;
        gbc.gridy = y;
        gbc.gridwidth = 2;
        JLabel info = new JLabel("<html>Pemilik boleh menetapkan harga jual di bawah harga beli<br>"
                + "dengan alasan yang dicatat di audit log.</html>");
        info.setFont(Theme.FONT_SMALL);
        info.setForeground(Theme.MUTED);
        wrapper.add(info, gbc);
        return wrapper;
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int y, String label, JTextField field) {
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
        JButton simpan = Theme.primary("Simpan Harga");
        simpan.addActionListener(e -> simpan());
        footer.add(batal);
        footer.add(simpan);
        return footer;
    }

    private void isiData() {
        hargaBeli.setText(Money.format(barang.getHargaBeli()));
        hargaJual.setText(Money.format(barang.getHargaJual()));
    }

    private void simpan() {
        try {
            barang.setHargaBeli(Ui.uang(hargaBeli.getText()));
            barang.setHargaJual(Ui.uang(hargaJual.getText()));
            String alasanTeks = alasan.getText() == null ? "" : alasan.getText().trim();
            if (session.getPengguna().getRole() == Role.PEMILIK
                    && barang.getHargaJual() < barang.getHargaBeli()
                    && alasanTeks.isBlank()) {
                Ui.error(this, "Harga jual di bawah harga beli wajib disertai alasan Pemilik.");
                return;
            }
            ctx.barangService.simpan(session, barang, alasanTeks.isBlank() ? null : alasanTeks);
            tersimpan = true;
            dispose();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    public boolean isTersimpan() {
        return tersimpan;
    }
}
