package id.sinarmart.client.ui.owner;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.core.model.Session;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;

public class PengaturanPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final JTextField nama = Theme.field(24);
    private final JTextField alamat1 = Theme.field(30);
    private final JTextField alamat2 = Theme.field(30);
    private final JTextField alamat3 = Theme.field(30);
    private final JTextField footer = Theme.field(30);
    private final JTextField pajak = Theme.field(8);
    private final JTextField serverUrl = Theme.field(28);
    private final JTextField apiKey = Theme.field(24);
    private final JCheckBox forceOffline = new JCheckBox("Paksa mode offline");
    private final JCheckBox simulateLoss = new JCheckBox("Simulasi respons server hilang (uji idempotensi)");
    private final JLabel status = new JLabel();

    public PengaturanPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(Theme.title("Pengaturan"));
        heading.add(Theme.subtitle("Ubah identitas toko, pajak, dan koneksi server. Perubahan pajak berlaku untuk transaksi berikutnya."));
        add(heading, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 4, 5, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        int y = 0;
        add(form, gbc, y++, "Nama toko", nama);
        add(form, gbc, y++, "Alamat baris 1", alamat1);
        add(form, gbc, y++, "Alamat baris 2", alamat2);
        add(form, gbc, y++, "Alamat baris 3", alamat3);
        add(form, gbc, y++, "Footer struk", footer);
        add(form, gbc, y++, "Pajak (%)", pajak);
        add(form, gbc, y++, "URL server", serverUrl);
        add(form, gbc, y++, "API key server", apiKey);
        gbc.gridx = 0;
        gbc.gridy = y++;
        gbc.gridwidth = 2;
        forceOffline.setOpaque(false);
        forceOffline.setFont(Theme.FONT);
        simulateLoss.setOpaque(false);
        simulateLoss.setFont(Theme.FONT);
        form.add(forceOffline, gbc);
        gbc.gridy = y++;
        form.add(simulateLoss, gbc);
        gbc.gridy = y++;
        status.setFont(Theme.FONT_SMALL);
        status.setForeground(Theme.MUTED);
        form.add(status, gbc);

        JScrollPane scroll = new JScrollPane(form);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        add(scroll, BorderLayout.CENTER);

        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footerPanel.setOpaque(false);
        JButton test = Theme.secondary("Tes koneksi server");
        test.addActionListener(e -> testKoneksi());
        JButton simpan = Theme.primary("Simpan pengaturan");
        simpan.addActionListener(e -> simpan());
        footerPanel.add(test);
        footerPanel.add(simpan);
        add(footerPanel, BorderLayout.SOUTH);
        refreshData();
    }

    private void add(JPanel panel, GridBagConstraints gbc, int y, String label, JTextField field) {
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

    @Override
    public void refreshData() {
        Map<String, String> settings = ctx.settingsService.semua();
        nama.setText(settings.getOrDefault("toko.nama", "TOKO SINAR MART"));
        alamat1.setText(settings.getOrDefault("toko.alamat1", ""));
        alamat2.setText(settings.getOrDefault("toko.alamat2", ""));
        alamat3.setText(settings.getOrDefault("toko.alamat3", ""));
        footer.setText(settings.getOrDefault("struk.footer", ""));
        pajak.setText(settings.getOrDefault("pajak.persen", "0"));
        serverUrl.setText(ctx.config.get("server.url", "http://localhost:8080"));
        apiKey.setText(ctx.config.get("server.apiKey", ""));
        forceOffline.setSelected(ctx.config.getBoolean("sync.forceOffline", false));
        simulateLoss.setSelected(ctx.config.getBoolean("sync.simulateResponseLoss", false));
    }

    private void simpan() {
        try {
            Map<String, String> values = new LinkedHashMap<>();
            values.put("toko.nama", nama.getText().trim());
            values.put("toko.alamat1", alamat1.getText().trim());
            values.put("toko.alamat2", alamat2.getText().trim());
            values.put("toko.alamat3", alamat3.getText().trim());
            values.put("struk.footer", footer.getText().trim());
            values.put("pajak.persen", pajak.getText().trim());
            ctx.settingsService.simpanPengaturan(session, values);
            ctx.config.set("server.url", serverUrl.getText().trim());
            ctx.config.set("server.apiKey", apiKey.getText().trim());
            ctx.config.set("sync.forceOffline", String.valueOf(forceOffline.isSelected()));
            ctx.config.set("sync.simulateResponseLoss", String.valueOf(simulateLoss.isSelected()));
            ctx.config.save();
            Ui.sukses(this, "Pengaturan disimpan.");
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void testKoneksi() {
        try {
            ctx.config.set("server.url", serverUrl.getText().trim());
            ctx.config.set("server.apiKey", apiKey.getText().trim());
            boolean online = ctx.gateway.online();
            status.setText(online ? "Server online." : "Server tidak terjangkau / mode offline.");
            status.setForeground(online ? Theme.SUCCESS : Theme.WARNING);
        } catch (RuntimeException e) {
            status.setText(e.getMessage());
            status.setForeground(Theme.DANGER);
        }
    }
}
