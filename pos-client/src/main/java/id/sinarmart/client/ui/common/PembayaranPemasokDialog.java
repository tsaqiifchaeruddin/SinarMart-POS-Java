package id.sinarmart.client.ui.common;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.model.TipePembayaranPemasok;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.DetailPenerimaan;
import id.sinarmart.core.model.PenerimaanBarang;
import id.sinarmart.core.model.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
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
import java.time.LocalDate;

public class PembayaranPemasokDialog extends JDialog {
    private final AppContext ctx;
    private final Session session;
    private final JComboBox<PenerimaanBarang> penerimaan = new JComboBox<>();
    private final JComboBox<TipePembayaranPemasok> tipe = new JComboBox<>(TipePembayaranPemasok.values());
    private final JTextField jumlah = Theme.field(14);
    private final JTextField jatuhTempo = Theme.field(12);
    private boolean tersimpan;

    public PembayaranPemasokDialog(java.awt.Window owner, AppContext ctx, Session session) {
        super(owner, "Pembayaran Pemasok", ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.session = session;
        setSize(500, 360);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        add(buildForm(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        for (PenerimaanBarang pb : ctx.procurementService.listPenerimaan()) {
            if (pb.getStatus() == id.sinarmart.common.model.StatusPenerimaan.DISETUJUI) {
                penerimaan.addItem(pb);
            }
        }
        jatuhTempo.setText(TimeUtil.formatDate(TimeUtil.today().plusDays(14)));
        tipe.addActionListener(e -> updateJatuhTempo());
        penerimaan.addActionListener(e -> isiJumlah());
        isiJumlah();
        updateJatuhTempo();
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(16, 22, 10, 22));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        int y = 0;
        add(form, gbc, y++, "Penerimaan", penerimaan);
        add(form, gbc, y++, "Tipe", tipe);
        add(form, gbc, y++, "Jumlah (Rp)", jumlah);
        add(form, gbc, y++, "Jatuh tempo", jatuhTempo);
        JLabel hint = new JLabel("Pembayaran tunai langsung lunas; utang memiliki tanggal jatuh tempo.");
        hint.setFont(Theme.FONT_SMALL);
        hint.setForeground(Theme.MUTED);
        gbc.gridx = 0;
        gbc.gridy = y;
        gbc.gridwidth = 2;
        form.add(hint, gbc);
        return form;
    }

    private void add(JPanel panel, GridBagConstraints gbc, int y, String label, java.awt.Component field) {
        gbc.gridx = 0;
        gbc.gridy = y;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        panel.add(field, gbc);
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setBackground(Color.WHITE);
        JButton batal = Theme.secondary("Batal");
        batal.addActionListener(e -> dispose());
        JButton simpan = Theme.primary("Catat pembayaran");
        simpan.addActionListener(e -> simpan());
        footer.add(batal);
        footer.add(simpan);
        return footer;
    }

    private void updateJatuhTempo() {
        jatuhTempo.setEnabled(tipe.getSelectedItem() == TipePembayaranPemasok.UTANG);
    }

    private void isiJumlah() {
        PenerimaanBarang pb = (PenerimaanBarang) penerimaan.getSelectedItem();
        if (pb == null) {
            return;
        }
        long total = 0;
        for (DetailPenerimaan d : pb.getDetails()) {
            total += d.getHargaBeli() * d.getQtyBaik();
        }
        jumlah.setText(Money.format(total));
    }

    private void simpan() {
        try {
            PenerimaanBarang pb = (PenerimaanBarang) penerimaan.getSelectedItem();
            if (pb == null) {
                Ui.error(this, "Tidak ada penerimaan yang disetujui.");
                return;
            }
            LocalDate tempo = null;
            if (tipe.getSelectedItem() == TipePembayaranPemasok.UTANG) {
                tempo = LocalDate.parse(jatuhTempo.getText().trim(), TimeUtil.DATE);
            }
            ctx.procurementService.catatPembayaran(session, pb.getId(),
                    (TipePembayaranPemasok) tipe.getSelectedItem(), Ui.uang(jumlah.getText()), tempo);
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
