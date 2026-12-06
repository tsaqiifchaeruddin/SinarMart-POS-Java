package id.sinarmart.client.ui;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.login.AdminLoginFrame;
import id.sinarmart.client.ui.login.KasirLoginFrame;
import id.sinarmart.client.ui.login.PemilikLoginFrame;
import id.sinarmart.common.model.Role;
import id.sinarmart.common.util.TimeUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class LauncherFrame extends JFrame {
    private final AppContext context;
    private final JLabel serverLabel = new JLabel("Memeriksa server...");

    public LauncherFrame(AppContext context) {
        super("Sinar Mart POS");
        this.context = context;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(980, 640);
        setMinimumSize(new Dimension(900, 580));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(buildHero(), BorderLayout.WEST);
        root.add(buildContent(), BorderLayout.CENTER);
        setContentPane(root);
        cekServer();
    }

    private JPanel buildHero() {
        JPanel hero = new JPanel();
        hero.setBackground(Theme.PRIMARY_DARK);
        hero.setPreferredSize(new Dimension(360, 0));
        hero.setLayout(new BoxLayout(hero, BoxLayout.Y_AXIS));
        hero.setBorder(BorderFactory.createEmptyBorder(46, 34, 30, 34));

        JLabel logo = new JLabel("SM");
        logo.setOpaque(true);
        logo.setBackground(Theme.ACCENT);
        logo.setForeground(new Color(69, 26, 3));
        logo.setFont(new Font("Segoe UI", Font.BOLD, 28));
        logo.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.add(logo);
        hero.add(Box.createVerticalStrut(28));

        JLabel name = new JLabel("<html>TOKO<br>SINAR MART</html>");
        name.setForeground(Color.WHITE);
        name.setFont(new Font("Segoe UI", Font.BOLD, 34));
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.add(name);
        hero.add(Box.createVerticalStrut(14));

        JLabel address = new JLabel("<html>Jl. Melati Raya No. 45, RT 004/RW 006<br>"
                + "Jurangmangu Timur, Pondok Aren<br>Kota Tangerang Selatan, Banten 15222</html>");
        address.setForeground(new Color(209, 250, 229));
        address.setFont(Theme.FONT_SMALL);
        address.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.add(address);
        hero.add(Box.createVerticalStrut(28));

        JLabel line = new JLabel("Sistem Kasir & Stok Terpadu");
        line.setForeground(Theme.ACCENT);
        line.setFont(Theme.FONT_BOLD);
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.add(line);

        hero.add(Box.createVerticalGlue());
        serverLabel.setForeground(new Color(209, 250, 229));
        serverLabel.setFont(Theme.FONT_SMALL);
        serverLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.add(serverLabel);
        hero.add(Box.createVerticalStrut(8));
        JLabel version = new JLabel("Versi 1.0.0  |  " + TimeUtil.formatDate(TimeUtil.today()));
        version.setForeground(new Color(134, 239, 172));
        version.setFont(Theme.FONT_SMALL);
        version.setAlignmentX(Component.LEFT_ALIGNMENT);
        hero.add(version);
        return hero;
    }

    private JPanel buildContent() {
        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(38, 44, 28, 44));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = Theme.title("Pilih halaman masuk");
        JLabel subtitle = Theme.subtitle("Setiap peran memiliki halaman login dan hak akses yang berbeda.");
        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(subtitle);
        content.add(heading, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 3, 16, 0));
        cards.setOpaque(false);
        cards.setBorder(BorderFactory.createEmptyBorder(30, 0, 24, 0));
        cards.add(roleCard("P", "PEMILIK", "Pantau laporan, atur harga, dan setujui retur/pengadaan.",
                Theme.PRIMARY, Role.PEMILIK));
        cards.add(roleCard("K", "KASIR", "Layani penjualan, pembayaran, cetak struk, dan retur.",
                new Color(29, 78, 216), Role.KASIR));
        cards.add(roleCard("A", "ADMIN GUDANG", "Kelola barang, stok, harga, dan penerimaan pemasok.",
                new Color(180, 83, 9), Role.ADMIN_GUDANG));
        content.add(cards, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JLabel note = Theme.subtitle("Aplikasi tetap dapat melayani transaksi saat internet mati; data dikirim saat online.");
        footer.add(note, BorderLayout.WEST);
        JButton close = Theme.secondary("Keluar");
        close.addActionListener(e -> {
            context.close();
            System.exit(0);
        });
        footer.add(close, BorderLayout.EAST);
        content.add(footer, BorderLayout.SOUTH);
        return content;
    }

    private JPanel roleCard(String icon, String title, String description, Color color, Role role) {
        JPanel card = Theme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(24, 20, 20, 20)));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel iconLabel = new JLabel(icon);
        iconLabel.setOpaque(true);
        iconLabel.setBackground(color);
        iconLabel.setForeground(Color.WHITE);
        iconLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        iconLabel.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        iconLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(iconLabel);
        card.add(Box.createVerticalStrut(22));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.FONT_BOLD.deriveFont(15f));
        titleLabel.setForeground(Theme.TEXT);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(titleLabel);
        card.add(Box.createVerticalStrut(8));

        JLabel desc = new JLabel("<html>" + description + "</html>");
        desc.setFont(Theme.FONT_SMALL);
        desc.setForeground(Theme.MUTED);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(desc);
        card.add(Box.createVerticalGlue());

        JButton masuk = Theme.button("Masuk sebagai " + role.label(), color, Color.WHITE);
        masuk.setAlignmentX(Component.LEFT_ALIGNMENT);
        masuk.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        masuk.addActionListener(e -> bukaLogin(role));
        card.add(Box.createVerticalStrut(18));
        card.add(masuk);

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                bukaLogin(role);
            }
        });
        return card;
    }

    private void bukaLogin(Role role) {
        JFrame frame = switch (role) {
            case PEMILIK -> new PemilikLoginFrame(context, this);
            case KASIR -> new KasirLoginFrame(context, this);
            case ADMIN_GUDANG -> new AdminLoginFrame(context, this);
        };
        setVisible(false);
        frame.setVisible(true);
    }

    public void tampilkanLagi() {
        setVisible(true);
        toFront();
        cekServer();
    }

    private void cekServer() {
        serverLabel.setText("Memeriksa koneksi server...");
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return context.gateway.online();
            }

            @Override
            protected void done() {
                try {
                    boolean online = get();
                    serverLabel.setText(online ? "● Server online" : "● Mode offline (data masuk antrean)");
                    serverLabel.setForeground(online ? new Color(134, 239, 172) : new Color(253, 230, 138));
                } catch (Exception e) {
                    serverLabel.setText("● Mode offline (data masuk antrean)");
                    serverLabel.setForeground(new Color(253, 230, 138));
                }
            }
        }.execute();
    }
}
