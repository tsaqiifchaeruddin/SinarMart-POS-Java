package id.sinarmart.client.ui.cashier;

import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.model.KondisiBarang;
import id.sinarmart.common.util.Money;
import id.sinarmart.core.model.DetailTransaksi;
import id.sinarmart.core.service.ReturService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

public class ReturDialog extends JDialog {
    private final List<DetailTransaksi> details;
    private final List<JCheckBox> checks = new ArrayList<>();
    private final List<JTextField> qtys = new ArrayList<>();
    private final List<JComboBox<KondisiBarang>> kondisis = new ArrayList<>();
    private final JTextField alasan = Theme.field(30);
    private List<ReturService.ReturLine> hasil;

    public ReturDialog(java.awt.Window owner, List<DetailTransaksi> details) {
        super(owner, "Ajukan Retur", ModalityType.APPLICATION_MODAL);
        this.details = details;
        setSize(760, 520);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        add(buildTable(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
    }

    private JPanel buildTable() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(Color.WHITE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(12, 16, 6, 16));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridy = 0;
        addHead(wrapper, gbc, 0, "Pilih");
        addHead(wrapper, gbc, 1, "Barang");
        addHead(wrapper, gbc, 2, "Dibeli");
        addHead(wrapper, gbc, 3, "Qty retur");
        addHead(wrapper, gbc, 4, "Kondisi");
        addHead(wrapper, gbc, 5, "Refund/unit");
        int y = 1;
        for (DetailTransaksi d : details) {
            gbc.gridy = y++;
            gbc.gridx = 0;
            gbc.weightx = 0;
            JCheckBox check = new JCheckBox();
            checks.add(check);
            wrapper.add(check, gbc);
            gbc.gridx = 1;
            gbc.weightx = 1;
            wrapper.add(new JLabel(d.getNamaBarang()), gbc);
            gbc.gridx = 2;
            gbc.weightx = 0;
            wrapper.add(new JLabel(String.valueOf(d.getQty())), gbc);
            gbc.gridx = 3;
            JTextField qty = Theme.field(4);
            qty.setText("1");
            qtys.add(qty);
            wrapper.add(qty, gbc);
            gbc.gridx = 4;
            JComboBox<KondisiBarang> kondisi = new JComboBox<>(KondisiBarang.values());
            kondisis.add(kondisi);
            wrapper.add(kondisi, gbc);
            gbc.gridx = 5;
            wrapper.add(new JLabel(Money.rupiah(d.getHargaJual())), gbc);
        }
        gbc.gridy = y + 1;
        gbc.gridx = 0;
        gbc.gridwidth = 6;
        JLabel note = new JLabel("Refund dihitung dari nilai bersih setelah diskon dan pajak. Retur maksimal 2 hari dari pembelian.");
        note.setFont(Theme.FONT_SMALL);
        note.setForeground(Theme.MUTED);
        wrapper.add(note, gbc);
        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private void addHead(JPanel panel, GridBagConstraints gbc, int x, String text) {
        gbc.gridx = x;
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_BOLD);
        panel.add(label, gbc);
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createEmptyBorder(8, 16, 12, 16));
        JPanel reason = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        reason.setOpaque(false);
        reason.add(new JLabel("Alasan retur *"));
        reason.add(alasan);
        footer.add(reason, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton batal = Theme.secondary("Batal");
        batal.addActionListener(e -> dispose());
        JButton ajukan = Theme.primary("Ajukan");
        ajukan.addActionListener(e -> ajukan());
        actions.add(batal);
        actions.add(ajukan);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private void ajukan() {
        if (alasan.getText().isBlank()) {
            Ui.error(this, "Alasan retur wajib diisi.");
            return;
        }
        List<ReturService.ReturLine> lines = new ArrayList<>();
        boolean ada = false;
        for (int i = 0; i < details.size(); i++) {
            if (!checks.get(i).isSelected()) {
                continue;
            }
            ada = true;
            try {
                int qty = Integer.parseInt(qtys.get(i).getText().trim());
                DetailTransaksi d = details.get(i);
                if (qty <= 0 || qty > d.getQty()) {
                    Ui.error(this, "Qty retur " + d.getNamaBarang() + " harus 1.." + d.getQty() + ".");
                    return;
                }
                lines.add(new ReturService.ReturLine(d.getBarangId(), qty,
                        (KondisiBarang) kondisis.get(i).getSelectedItem()));
            } catch (NumberFormatException e) {
                Ui.error(this, "Qty retur harus berupa angka.");
                return;
            }
        }
        if (!ada) {
            Ui.error(this, "Pilih minimal satu barang.");
            return;
        }
        hasil = lines;
        dispose();
    }

    public List<ReturService.ReturLine> getHasil() {
        return hasil;
    }

    public String getAlasan() {
        return alasan.getText().trim();
    }
}
