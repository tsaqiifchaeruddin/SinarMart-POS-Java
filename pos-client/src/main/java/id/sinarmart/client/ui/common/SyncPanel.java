package id.sinarmart.client.ui.common;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.net.SyncScheduler;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.model.StatusSync;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.OutboxItem;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.List;

public class SyncPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final DefaultTableModel model = Ui.model("ID", "Jenis", "Referensi", "Status", "Percobaan", "Error", "Jadwal coba");
    private final JTable table = new JTable(model);
    private final JLabel status = new JLabel("Memeriksa...");
    private final JCheckBox forceOffline = new JCheckBox("Paksa offline");

    public SyncPanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new javax.swing.BoxLayout(texts, javax.swing.BoxLayout.Y_AXIS));
        texts.add(Theme.title("Sinkronisasi Server"));
        texts.add(Theme.subtitle("Transaksi dan retur disimpan lokal lebih dulu, lalu dikirim ke MySQL server."));
        heading.add(texts, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        forceOffline.setOpaque(false);
        forceOffline.setFont(Theme.FONT);
        forceOffline.addActionListener(e -> toggleOffline());
        JButton tes = Theme.secondary("Tes server");
        tes.addActionListener(e -> tes());
        JButton kirim = Theme.primary("Kirim sekarang");
        kirim.addActionListener(e -> {
            ctx.syncScheduler.trigger();
            status.setText("Mengirim antrean...");
        });
        actions.add(forceOffline);
        actions.add(tes);
        actions.add(kirim);
        heading.add(actions, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);

        Theme.styleTable(table);
        Ui.formatColumns(table, 50, 100, 140, 90, 70, 330, 120);
        add(Theme.scroll(table), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        status.setFont(Theme.FONT_SMALL);
        footer.add(status, BorderLayout.WEST);
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        footer.add(refresh, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
        ctx.syncScheduler.addListener(event -> SwingUtilities.invokeLater(() -> {
            if (event.error() != null) {
                status.setText("● Offline: " + event.error());
                status.setForeground(Theme.WARNING);
            } else if (event.report() != null) {
                status.setText("● Online • " + event.report().ringkasan());
                status.setForeground(Theme.SUCCESS);
            }
            refreshData();
        }));
        forceOffline.setSelected(ctx.config.getBoolean("sync.forceOffline", false));
        refreshData();
    }

    private void toggleOffline() {
        ctx.config.set("sync.forceOffline", String.valueOf(forceOffline.isSelected()));
        ctx.config.save();
    }

    private void tes() {
        boolean online = ctx.gateway.online();
        status.setText(online ? "● Server online" : "● Server tidak terjangkau");
        status.setForeground(online ? Theme.SUCCESS : Theme.WARNING);
    }

    @Override
    public void refreshData() {
        try {
            List<OutboxItem> items = ctx.syncService.semuaAntrean();
            model.setRowCount(0);
            for (OutboxItem item : items) {
                model.addRow(new Object[]{item.getId(), item.getJenis(), item.getIdempotencyKey(),
                        item.getStatus().label(), item.getAttempts(),
                        item.getLastError() == null ? "" : item.getLastError(),
                        item.getNextAttempt() == null ? "" : TimeUtil.formatDateTime(item.getNextAttempt())});
            }
            long pending = items.stream().filter(i -> i.getStatus() != StatusSync.TERKIRIM).count();
            status.setText("Antrean belum terkirim: " + pending + ". Mode: "
                    + (ctx.config.getBoolean("sync.forceOffline", false) ? "offline paksa" : "otomatis"));
            status.setForeground(pending == 0 ? Theme.SUCCESS : Theme.WARNING);
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }
}
