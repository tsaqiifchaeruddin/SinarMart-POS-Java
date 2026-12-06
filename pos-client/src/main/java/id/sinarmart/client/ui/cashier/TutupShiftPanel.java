package id.sinarmart.client.ui.cashier;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.util.Money;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.model.Shift;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Optional;

public class TutupShiftPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final JPanel content = new JPanel(new BorderLayout(0, 12));
    private final JTextField uangFisik = Theme.field(14);
    private final JTextField catatan = Theme.field(24);

    public TutupShiftPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(Theme.title("Tutup Shift"));
        heading.add(Theme.subtitle("Hitung uang fisik di drawer. Selisih akan dicatat sebagai temuan."));
        add(heading, BorderLayout.NORTH);
        content.setOpaque(false);
        add(content, BorderLayout.CENTER);
        refreshData();
    }

    @Override
    public void refreshData() {
        content.removeAll();
        try {
            Optional<Shift> open = ctx.shiftService.shiftTerbuka(session);
            if (open.isEmpty()) {
                content.add(Theme.subtitle("Tidak ada shift terbuka."), BorderLayout.NORTH);
            } else {
                content.add(buildForm(ctx.shiftService.muatShiftBerjalan(session)), BorderLayout.NORTH);
            }
        } catch (RuntimeException e) {
            content.add(new JLabel(e.getMessage()), BorderLayout.NORTH);
        }
        content.revalidate();
        content.repaint();
    }

    private JPanel buildForm(Shift shift) {
        JPanel card = Theme.card(new BorderLayout(0, 12));
        JPanel metrics = new JPanel(new GridLayout(3, 3, 12, 10));
        metrics.setOpaque(false);
        metrics.add(metric("Modal awal", shift.getModalAwal()));
        metrics.add(metric("Penjualan tunai", shift.getTotalTunai()));
        metrics.add(metric("Refund tunai", -shift.getTotalRefundTunai()));
        metrics.add(metric("Ambil kas", -shift.getTotalAmbilKas()));
        metrics.add(metric("Setor kas", shift.getTotalSetorKas()));
        metrics.add(metric("Uang seharusnya", shift.uangSeharusnya()));
        card.add(metrics, BorderLayout.NORTH);

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        form.setOpaque(false);
        form.add(new JLabel("Uang fisik di drawer (Rp)"));
        form.add(uangFisik);
        form.add(new JLabel("Catatan"));
        form.add(catatan);
        JButton tutup = Theme.primary("Tutup Shift");
        tutup.addActionListener(e -> tutup(shift));
        form.add(tutup);
        card.add(form, BorderLayout.CENTER);
        return card;
    }

    private JPanel metric(String title, long value) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(Theme.FONT_SMALL);
        t.setForeground(Theme.MUTED);
        JLabel v = new JLabel(Money.rupiah(value));
        v.setFont(new Font("Segoe UI", Font.BOLD, 18));
        v.setForeground(value < 0 ? Theme.DANGER : Theme.TEXT);
        panel.add(t);
        panel.add(v);
        return panel;
    }

    private void tutup(Shift shift) {
        try {
            long fisik = Ui.uang(uangFisik.getText());
            if (!Ui.konfirmasi(this, "Tutup shift sekarang? Tindakan ini tidak dapat dibatalkan.")) {
                return;
            }
            long seharusnya = shift.uangSeharusnya();
            ctx.shiftService.tutupShift(session, fisik, catatan.getText());
            long selisih = fisik - seharusnya;
            Ui.info(this, "Shift ditutup.\nUang seharusnya: " + Money.rupiah(seharusnya)
                    + "\nUang fisik: " + Money.rupiah(fisik)
                    + "\nSelisih: " + Money.rupiah(selisih));
            uangFisik.setText("");
            catatan.setText("");
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }
}
