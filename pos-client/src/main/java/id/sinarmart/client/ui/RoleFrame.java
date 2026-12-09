package id.sinarmart.client.ui;

import id.sinarmart.client.AppContext;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.Session;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.LinkedHashMap;
import java.util.Map;

public abstract class RoleFrame extends JFrame {
    protected final AppContext ctx;
    protected final Session session;
    protected final LauncherFrame launcher;
    private final JPanel menuPanel = new JPanel();
    private final JPanel content = new JPanel(new CardLayout());
    private final CardLayout cardLayout = (CardLayout) content.getLayout();
    private final Map<String, JButton> menuButtons = new LinkedHashMap<>();
    private final Map<String, JComponent> panels = new LinkedHashMap<>();
    private final JLabel clockLabel = new JLabel();
    private final JLabel syncLabel = new JLabel();
    private String firstKey;
    private int tick;

    protected RoleFrame(AppContext ctx, Session session, LauncherFrame launcher) {
        super("Sinar Mart - " + session.getPengguna().dashboardTitle());
        this.ctx = ctx;
        this.session = session;
        this.launcher = launcher;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1320, 840);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        add(buildHeader(), BorderLayout.NORTH);
        add(buildSidebar(), BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                logout();
            }
        });
        Timer timer = new Timer(1000, e -> tick());
        timer.start();
        tick();
    }

    protected abstract void buildMenus();

    protected final void addMenu(String key, String label, JComponent panel) {
        if (firstKey == null) {
            firstKey = key;
        }
        panels.put(key, panel);
        content.add(panel, key);
        JButton button = new JButton(label);
        button.setHorizontalAlignment(JButton.LEFT);
        button.setFont(Theme.FONT);
        button.setForeground(new Color(55, 65, 81));
        button.setBackground(new Color(249, 250, 251));
        button.setBorder(BorderFactory.createEmptyBorder(11, 18, 11, 18));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.addActionListener(e -> showPanel(key));
        menuButtons.put(key, button);
        menuPanel.add(button);
        menuPanel.add(Box.createVerticalStrut(3));
    }

    protected final void finishMenus() {
        if (firstKey != null) {
            showPanel(firstKey);
        }
    }

    protected final void showPanel(String key) {
        cardLayout.show(content, key);
        for (Map.Entry<String, JButton> entry : menuButtons.entrySet()) {
            boolean active = entry.getKey().equals(key);
            entry.getValue().setBackground(active ? Theme.PRIMARY_LIGHT : new Color(249, 250, 251));
            entry.getValue().setForeground(active ? Theme.PRIMARY_DARK : new Color(55, 65, 81));
            entry.getValue().setFont(active ? Theme.FONT_BOLD : Theme.FONT);
        }
        JComponent panel = panels.get(key);
        if (panel instanceof Refreshable refreshable) {
            try {
                refreshable.refreshData();
            } catch (RuntimeException e) {
                Ui.exception(this, e);
            }
        }
    }

    public final void setStatus(String text, Color color) {
        syncLabel.setText(text);
        syncLabel.setForeground(color);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 22, 12, 22)));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("TOKO SINAR MART");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(Theme.PRIMARY_DARK);
        JLabel subtitle = new JLabel(session.getPengguna().dashboardTitle());
        subtitle.setFont(Theme.FONT_SMALL);
        subtitle.setForeground(Theme.MUTED);
        left.add(title);
        left.add(subtitle);
        header.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        syncLabel.setFont(Theme.FONT_SMALL);
        syncLabel.setForeground(Theme.MUTED);
        right.add(syncLabel);
        clockLabel.setFont(Theme.FONT_SMALL);
        clockLabel.setForeground(Theme.MUTED);
        right.add(clockLabel);
        right.add(Theme.badge(session.getPengguna().getRole().label(), roleColor()));
        JLabel user = new JLabel(session.getPengguna().getNama());
        user.setFont(Theme.FONT_BOLD);
        right.add(user);
        JButton logout = Theme.secondary("Keluar");
        logout.addActionListener(e -> logout());
        right.add(logout);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSidebar() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setPreferredSize(new Dimension(220, 0));
        wrapper.setBackground(new Color(249, 250, 251));
        wrapper.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));
        menuPanel.setLayout(new BoxLayout(menuPanel, BoxLayout.Y_AXIS));
        menuPanel.setBackground(new Color(249, 250, 251));
        menuPanel.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));
        buildMenus();
        wrapper.add(menuPanel, BorderLayout.NORTH);
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.setBorder(BorderFactory.createEmptyBorder(0, 14, 18, 14));
        JLabel app = new JLabel("Sinar Mart POS 1.1");
        app.setFont(Theme.FONT_SMALL);
        app.setForeground(Theme.MUTED);
        footer.add(app);
        wrapper.add(footer, BorderLayout.SOUTH);
        return wrapper;
    }

    protected Color roleColor() {
        return switch (session.getPengguna().getRole()) {
            case PEMILIK -> Theme.PRIMARY;
            case KASIR -> Theme.INFO;
            case ADMIN_GUDANG -> Theme.WARNING;
        };
    }

    private void tick() {
        clockLabel.setText(TimeUtil.formatDateTime(TimeUtil.now()));
        tick++;
        if (tick % 10 == 0) {
            try {
                int pending = ctx.syncService.pendingCount();
                boolean online = ctx.gateway.online();
                setStatus((online ? "● Online" : "● Offline") + "  |  Antrean " + pending,
                        online ? Theme.SUCCESS : Theme.WARNING);
            } catch (RuntimeException e) {
                setStatus("● Offline", Theme.WARNING);
            }
        }
    }

    protected void logout() {
        if (session.hasShift()) {
            if (!Ui.konfirmasi(this, "Shift kasir masih terbuka. Keluar tanpa menutup shift?")) {
                return;
            }
        } else if (!Ui.konfirmasi(this, "Keluar dari aplikasi?")) {
            return;
        }
        dispose();
        launcher.tampilkanLagi();
    }
}
