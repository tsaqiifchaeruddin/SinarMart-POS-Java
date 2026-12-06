package id.sinarmart.client.ui.cashier;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.model.TipeMutasiKas;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.model.Shift;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Optional;

public class ShiftPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final JPanel content = new JPanel(new BorderLayout(0, 12));
    private final JTextField modalAwal = Theme.field(14);
    private final JLabel statusLabel = new JLabel();
    private final JPanel metrics = new JPanel(new GridLayout(2, 3, 10, 8));

    public ShiftPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(Theme.title("Shift Kasir"));
        heading.add(Theme.subtitle("Buka shift, catat kas masuk/keluar, lalu tutup shift di akhir."));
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
                session.setShiftAktif(null);
                content.add(buildClosed(), BorderLayout.NORTH);
            } else {
                Shift shift = ctx.shiftService.muatShiftBerjalan(session);
                content.add(buildOpen(shift), BorderLayout.NORTH);
            }
        } catch (RuntimeException e) {
            content.add(new JLabel(e.getMessage()), BorderLayout.NORTH);
        }
        content.revalidate();
        content.repaint();
    }

    private JPanel buildClosed() {
        JPanel card = Theme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Belum ada shift terbuka");
        title.setFont(Theme.FONT_BOLD.deriveFont(16f));
        JLabel hint = Theme.subtitle("Masukkan modal awal kas di drawer, lalu buka shift.");
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.add(new JLabel("Modal awal (Rp)"));
        row.add(modalAwal);
        JButton buka = Theme.primary("Buka Shift");
        buka.addActionListener(e -> bukaShift());
        row.add(buka);
        card.add(title);
        card.add(Box.createVerticalStrut(4));
        card.add(hint);
        card.add(Box.createVerticalStrut(14));
        card.add(row);
        return card;
    }

    private void bukaShift() {
        try {
            long modal = Ui.uang(modalAwal.getText());
            ctx.shiftService.bukaShift(session, modal);
            modalAwal.setText("");
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private JPanel buildOpen(Shift shift) {
        JPanel wrapper = new JPanel(new BorderLayout(0, 12));
        wrapper.setOpaque(false);
        JPanel header = Theme.card(new BorderLayout());
        JLabel title = new JLabel("Shift #" + shift.getId() + " sedang terbuka");
        title.setFont(Theme.FONT_BOLD.deriveFont(16f));
        JLabel since = Theme.subtitle("Dibuka " + TimeUtil.formatDateTime(shift.getWaktuBuka())
                + " oleh " + shift.getKasirNama());
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(title);
        texts.add(since);
        header.add(texts, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton ambil = Theme.warning("Ambil kas");
        ambil.addActionListener(e -> mutasi(TipeMutasiKas.AMBIL));
        JButton setor = Theme.secondary("Setor kas");
        setor.addActionListener(e -> mutasi(TipeMutasiKas.SETOR));
        actions.add(ambil);
        actions.add(setor);
        header.add(actions, BorderLayout.EAST);
        wrapper.add(header, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(2, 3, 12, 10));
        cards.setOpaque(false);
        cards.add(metric("Modal awal", shift.getModalAwal(), Theme.TEXT));
        cards.add(metric("Penjualan tunai", shift.getTotalTunai(), Theme.SUCCESS));
        cards.add(metric("Penjualan non-tunai", shift.getTotalNonTunai(), Theme.INFO));
        cards.add(metric("Refund tunai", shift.getTotalRefundTunai(), Theme.DANGER));
        cards.add(metric("Ambil / setor kas", shift.getTotalAmbilKas() - shift.getTotalSetorKas(), Theme.WARNING));
        cards.add(metric("Uang seharusnya", shift.uangSeharusnya(), Theme.PRIMARY));
        wrapper.add(cards, BorderLayout.CENTER);

        JLabel note = Theme.subtitle("Gunakan menu Tutup Shift untuk menghitung uang fisik dan melihat selisih.");
        wrapper.add(note, BorderLayout.SOUTH);
        return wrapper;
    }

    private JPanel metric(String title, long value, Color color) {
        JPanel card = Theme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(Theme.FONT_SMALL);
        t.setForeground(Theme.MUTED);
        JLabel v = new JLabel(Money.rupiah(value));
        v.setFont(new Font("Segoe UI", Font.BOLD, 20));
        v.setForeground(color);
        card.add(t);
        card.add(Box.createVerticalStrut(6));
        card.add(v);
        return card;
    }

    private void mutasi(TipeMutasiKas tipe) {
        try {
            String jumlah = JOptionPane.showInputDialog(this, "Jumlah " + tipe.name().toLowerCase() + " (Rp):",
                    "Mutasi Kas", JOptionPane.QUESTION_MESSAGE);
            if (jumlah == null) {
                return;
            }
            long value = Ui.uang(jumlah);
            String alasan = JOptionPane.showInputDialog(this, "Alasan:", "Mutasi Kas", JOptionPane.QUESTION_MESSAGE);
            if (alasan == null || alasan.isBlank()) {
                Ui.error(this, "Alasan wajib diisi.");
                return;
            }
            String approver = null;
            if (tipe == TipeMutasiKas.AMBIL) {
                JTextField user = Theme.field(12);
                JPasswordField pass = new JPasswordField(12);
                JPanel panel = new JPanel(new GridLayout(4, 1, 4, 4));
                panel.add(new JLabel("Ambil kas memerlukan persetujuan Pemilik."));
                panel.add(new JLabel("Username Pemilik:"));
                panel.add(user);
                panel.add(new JLabel("Password Pemilik:"));
                panel.add(pass);
                if (JOptionPane.showConfirmDialog(this, panel, "Persetujuan Pemilik",
                        JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
                    return;
                }
                if (!ctx.auth.verifyOwner(user.getText().trim(), new String(pass.getPassword()))) {
                    Ui.error(this, "Persetujuan Pemilik tidak valid.");
                    return;
                }
                approver = user.getText().trim();
            }
            ctx.shiftService.catatMutasi(session, tipe, value, alasan, approver);
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }
}
