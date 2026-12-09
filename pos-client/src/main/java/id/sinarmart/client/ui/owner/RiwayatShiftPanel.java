package id.sinarmart.client.ui.owner;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.MutasiKas;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.model.Shift;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Pemilik dapat melihat riwayat shift semua kasir beserta rincian keuangannya. */
public class RiwayatShiftPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final JTextField mulai = Theme.field(10);
    private final JTextField selesai = Theme.field(10);
    private final DefaultTableModel model = Ui.model(
            "Shift", "Dibuka", "Ditutup", "Kasir", "Status", "Trx",
            "Tunai", "Non-tunai", "Refund", "Ambil", "Setor",
            "Seharusnya", "Fisik", "Selisih");
    private final JTable table = new JTable(model);
    private final List<Shift> data = new ArrayList<>();
    private final JPanel detail = new JPanel(new BorderLayout(0, 8));

    public RiwayatShiftPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(Theme.title("Riwayat Shift Kasir"));
        texts.add(Theme.subtitle("Lihat seluruh shift kasir, uang laci, refund, mutasi kas, dan selisih."));
        heading.add(texts, BorderLayout.WEST);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        filters.setOpaque(false);
        mulai.setText(TimeUtil.formatDate(TimeUtil.today().minusDays(7)));
        selesai.setText(TimeUtil.formatDate(TimeUtil.today()));
        JButton muat = Theme.primary("Tampilkan");
        muat.addActionListener(e -> refreshData());
        filters.add(new JLabel("Dari"));
        filters.add(mulai);
        filters.add(new JLabel("s.d."));
        filters.add(selesai);
        filters.add(muat);
        heading.add(filters, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);

        Theme.styleTable(table);
        Ui.formatColumns(table, 55, 110, 110, 130, 60, 45, 90, 95, 85, 80, 80, 100, 90, 80);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                tampilkanDetail();
            }
        });
        add(Theme.scroll(table), BorderLayout.CENTER);

        detail.setOpaque(false);
        detail.setPreferredSize(new java.awt.Dimension(0, 245));
        add(detail, BorderLayout.SOUTH);
        refreshData();
    }

    @Override
    public void refreshData() {
        try {
            LocalDate dari = LocalDate.parse(mulai.getText().trim(), TimeUtil.DATE);
            LocalDate sampai = LocalDate.parse(selesai.getText().trim(), TimeUtil.DATE);
            if (sampai.isBefore(dari)) {
                throw new IllegalArgumentException("Tanggal selesai tidak boleh sebelum tanggal mulai.");
            }
            data.clear();
            data.addAll(ctx.shiftService.riwayatShift(session, dari, sampai));
            model.setRowCount(0);
            for (Shift s : data) {
                model.addRow(new Object[]{
                        "#" + s.getId(),
                        TimeUtil.formatDateTime(s.getWaktuBuka()),
                        s.getWaktuTutup() == null ? "-" : TimeUtil.formatDateTime(s.getWaktuTutup()),
                        s.getKasirNama(),
                        s.getStatus().name(),
                        s.getJumlahTransaksi(),
                        Money.format(s.getTotalTunai()),
                        Money.format(s.getTotalNonTunai()),
                        Money.format(s.getTotalRefundTunai()),
                        Money.format(s.getTotalAmbilKas()),
                        Money.format(s.getTotalSetorKas()),
                        Money.format(s.uangSeharusnya()),
                        s.isBuka() ? "-" : Money.format(s.getUangFisik()),
                        s.isBuka() ? "-" : Money.format(s.getSelisih())
                });
            }
            if (data.isEmpty()) {
                detail.removeAll();
                detail.add(Theme.subtitle("Tidak ada shift pada rentang tanggal tersebut."), BorderLayout.NORTH);
                detail.revalidate();
                detail.repaint();
            } else {
                table.setRowSelectionInterval(0, 0);
                tampilkanDetail();
            }
        } catch (DateTimeParseException e) {
            Ui.error(this, "Format tanggal harus dd/MM/yyyy.");
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void tampilkanDetail() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= data.size()) {
            return;
        }
        Shift s = data.get(row);
        detail.removeAll();

        JPanel card = Theme.card(new BorderLayout(0, 10));
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Shift #" + s.getId() + " - " + s.getKasirNama());
        title.setFont(Theme.FONT_BOLD.deriveFont(16f));
        JLabel info = Theme.subtitle("Dibuka " + TimeUtil.formatDateTime(s.getWaktuBuka())
                + (s.getWaktuTutup() == null ? " • masih terbuka" : " • ditutup " + TimeUtil.formatDateTime(s.getWaktuTutup()))
                + " • " + s.getStatus().name()
                + (s.getCatatan() == null || s.getCatatan().isBlank() ? "" : " • Catatan: " + s.getCatatan()));
        header.add(title);
        header.add(info);
        card.add(header, BorderLayout.NORTH);

        JPanel metrics = new JPanel(new GridLayout(3, 4, 12, 8));
        metrics.setOpaque(false);
        metrics.add(metric("Modal awal", Money.rupiah(s.getModalAwal()), Theme.TEXT));
        metrics.add(metric("Penjualan tunai", Money.rupiah(s.getTotalTunai()), Theme.SUCCESS));
        metrics.add(metric("Penjualan non-tunai", Money.rupiah(s.getTotalNonTunai()), Theme.INFO));
        metrics.add(metric("Total penjualan", Money.rupiah(s.getTotalTunai() + s.getTotalNonTunai()), Theme.PRIMARY));
        metrics.add(metric("Refund tunai", Money.rupiah(s.getTotalRefundTunai()), Theme.DANGER));
        metrics.add(metric("Ambil kas", Money.rupiah(s.getTotalAmbilKas()), Theme.WARNING));
        metrics.add(metric("Setor kas", Money.rupiah(s.getTotalSetorKas()), Theme.SUCCESS));
        metrics.add(metric("Uang seharusnya", Money.rupiah(s.uangSeharusnya()), Theme.PRIMARY));
        metrics.add(metric("Uang fisik", s.isBuka() ? "-" : Money.rupiah(s.getUangFisik()), Theme.TEXT));
        metrics.add(metric("Selisih", s.isBuka() ? "-" : Money.rupiah(s.getSelisih()),
                s.isBuka() || s.getSelisih() == 0 ? Theme.SUCCESS : Theme.DANGER));
        metrics.add(metric("Jumlah transaksi", String.valueOf(s.getJumlahTransaksi()), Theme.INFO));
        card.add(metrics, BorderLayout.CENTER);

        DefaultTableModel mutasiModel = Ui.model("Waktu", "Tipe", "Jumlah", "Alasan", "Disetujui oleh");
        JTable mutasiTable = new JTable(mutasiModel);
        Theme.styleTable(mutasiTable);
        Ui.formatColumns(mutasiTable, 115, 80, 100, 300, 150);
        for (MutasiKas m : ctx.shiftService.mutasi(s.getId())) {
            mutasiModel.addRow(new Object[]{
                    TimeUtil.formatDateTime(m.getWaktu()),
                    m.getTipe().name(),
                    Money.format(m.getJumlah()),
                    m.getAlasan(),
                    m.getDisetujuiOleh()
            });
        }
        JPanel mutasiWrapper = new JPanel(new BorderLayout(0, 4));
        mutasiWrapper.setOpaque(false);
        JLabel mutasiLabel = new JLabel("Mutasi kas");
        mutasiLabel.setFont(Theme.FONT_BOLD);
        mutasiWrapper.add(mutasiLabel, BorderLayout.NORTH);
        mutasiWrapper.add(Theme.scroll(mutasiTable), BorderLayout.CENTER);
        card.add(mutasiWrapper, BorderLayout.SOUTH);

        detail.add(card, BorderLayout.CENTER);
        detail.revalidate();
        detail.repaint();
    }

    private JPanel metric(String label, String value, Color color) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(label);
        title.setFont(Theme.FONT_SMALL);
        title.setForeground(Theme.MUTED);
        JLabel text = new JLabel(value);
        text.setFont(new Font("Segoe UI", Font.BOLD, 15));
        text.setForeground(color);
        panel.add(title);
        panel.add(Box.createVerticalStrut(3));
        panel.add(text);
        return panel;
    }
}
