package id.sinarmart.client.ui.cashier;

import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.model.MetodePembayaran;
import id.sinarmart.common.util.Money;
import id.sinarmart.core.model.NonTunai;
import id.sinarmart.core.model.Pembayaran;
import id.sinarmart.core.model.Tunai;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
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

public class PaymentDialog extends JDialog {
    private final long total;
    private final boolean butuhOwner;
    private final JComboBox<MetodePembayaran> metode = new JComboBox<>(MetodePembayaran.values());
    private final JTextField uang = Theme.field(14);
    private final JTextField referensi = Theme.field(18);
    private final JTextField ownerUser = Theme.field(14);
    private final JTextField ownerPass = new javax.swing.JPasswordField(14);
    private final JTextField alasan = Theme.field(24);
    private final JLabel info = new JLabel();
    private Pembayaran hasil;

    public PaymentDialog(java.awt.Window owner, long total, long diskonManual) {
        super(owner, "Pembayaran", ModalityType.APPLICATION_MODAL);
        this.total = total;
        this.butuhOwner = diskonManual > 0;
        setSize(480, butuhOwner ? 560 : 430);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        add(buildForm(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        metode.addActionListener(e -> updateMode());
        updateMode();
    }

    private JPanel buildForm() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(Color.WHITE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(18, 24, 10, 24));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 3, 5, 3);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        int y = 0;
        JLabel totalLabel = new JLabel(Money.rupiah(total));
        totalLabel.setFont(Theme.FONT_TITLE);
        totalLabel.setForeground(Theme.PRIMARY);
        add(wrapper, gbc, y++, "Total tagihan", totalLabel);
        add(wrapper, gbc, y++, "Metode", metode);
        add(wrapper, gbc, y++, "Uang diterima", uang);
        add(wrapper, gbc, y++, "Referensi/bukti", referensi);
        if (butuhOwner) {
            gbc.gridx = 0;
            gbc.gridy = y++;
            gbc.gridwidth = 2;
            JLabel note = new JLabel("Diskon manual memerlukan persetujuan Pemilik.");
            note.setForeground(Theme.WARNING);
            note.setFont(Theme.FONT_SMALL);
            wrapper.add(note, gbc);
            gbc.gridwidth = 1;
            add(wrapper, gbc, y++, "Username Pemilik", ownerUser);
            add(wrapper, gbc, y++, "Password Pemilik", ownerPass);
            add(wrapper, gbc, y++, "Alasan diskon", alasan);
        }
        gbc.gridx = 0;
        gbc.gridy = y;
        gbc.gridwidth = 2;
        info.setFont(Theme.FONT_SMALL);
        info.setForeground(Theme.MUTED);
        wrapper.add(info, gbc);
        return wrapper;
    }

    private void add(JPanel panel, GridBagConstraints gbc, int y, String label, Component field) {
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
        footer.setBorder(BorderFactory.createEmptyBorder(6, 18, 14, 18));
        JButton batal = Theme.secondary("Batal");
        batal.addActionListener(e -> dispose());
        JButton bayar = Theme.primary("Bayar");
        bayar.addActionListener(e -> bayar());
        footer.add(batal);
        footer.add(bayar);
        return footer;
    }

    private void updateMode() {
        MetodePembayaran m = (MetodePembayaran) metode.getSelectedItem();
        boolean tunai = m == MetodePembayaran.TUNAI;
        uang.setEnabled(tunai);
        referensi.setEnabled(!tunai);
        if (tunai) {
            info.setText("Kembalian dihitung otomatis. Pembayaran tunai boleh lebih dari total.");
            if (uang.getText().isBlank()) {
                uang.setText(String.valueOf(total));
            }
        } else {
            info.setText("Pembayaran non-tunai harus tepat " + Money.rupiah(total) + ".");
            uang.setText(String.valueOf(total));
        }
    }

    private void bayar() {
        try {
            MetodePembayaran m = (MetodePembayaran) metode.getSelectedItem();
            Pembayaran pembayaran;
            if (m == MetodePembayaran.TUNAI) {
                long diterima = Ui.uang(uang.getText());
                if (diterima < total) {
                    throw new IllegalArgumentException("Uang diterima kurang " + Money.rupiah(total - diterima) + ".");
                }
                pembayaran = new Tunai(diterima);
            } else {
                pembayaran = new NonTunai(m, total, referensi.getText());
            }
            hasil = pembayaran;
            dispose();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    public Pembayaran getHasil() {
        return hasil;
    }

    public String getOwnerUsername() {
        return ownerUser.getText().trim();
    }

    public String getOwnerPassword() {
        return ownerPass.getText();
    }

    public String getAlasanDiskon() {
        return alasan.getText().trim();
    }
}
