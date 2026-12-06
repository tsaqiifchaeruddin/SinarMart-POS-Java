package id.sinarmart.client.ui.login;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.LauncherFrame;
import id.sinarmart.client.ui.RoleFrame;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.model.Role;
import id.sinarmart.core.model.Pengguna;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.model.Shift;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public abstract class BaseLoginFrame extends JFrame {
    protected final AppContext ctx;
    protected final LauncherFrame launcher;
    private final Role role;
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JLabel errorLabel = new JLabel(" ");
    private final String demoUser;
    private final String demoPass;

    protected BaseLoginFrame(AppContext ctx, LauncherFrame launcher, Role role, String title, String subtitle,
                             Color color, String icon, String demoUser, String demoPass) {
        super("Login " + role.label() + " - Sinar Mart");
        this.ctx = ctx;
        this.launcher = launcher;
        this.role = role;
        this.demoUser = demoUser;
        this.demoPass = demoPass;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(860, 540);
        setMinimumSize(new Dimension(800, 500));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        add(buildLeft(title, subtitle, color, icon), BorderLayout.WEST);
        add(buildForm(color), BorderLayout.CENTER);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                kembali();
            }
        });
        getRootPane().setDefaultButton(findLoginButton());
    }

    private JButton loginButton;

    private JButton findLoginButton() {
        return loginButton;
    }

    private JPanel buildLeft(String title, String subtitle, Color color, String icon) {
        JPanel left = new JPanel();
        left.setPreferredSize(new Dimension(330, 0));
        left.setBackground(color);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBorder(BorderFactory.createEmptyBorder(48, 32, 34, 32));
        JLabel iconLabel = new JLabel(icon);
        iconLabel.setOpaque(true);
        iconLabel.setBackground(new Color(255, 255, 255, 35));
        iconLabel.setForeground(Color.WHITE);
        iconLabel.setFont(new Font("Segoe UI", Font.BOLD, 30));
        iconLabel.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        iconLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        left.add(iconLabel);
        left.add(Box.createVerticalStrut(28));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        left.add(titleLabel);
        left.add(Box.createVerticalStrut(12));
        JLabel subtitleLabel = new JLabel("<html>" + subtitle + "</html>");
        subtitleLabel.setForeground(new Color(255, 255, 255, 210));
        subtitleLabel.setFont(Theme.FONT);
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        left.add(subtitleLabel);
        left.add(Box.createVerticalGlue());
        JLabel store = new JLabel("<html><b>TOKO SINAR MART</b><br>"
                + "Jl. Melati Raya No. 45<br>Pondok Aren, Tangerang Selatan</html>");
        store.setForeground(new Color(255, 255, 255, 190));
        store.setFont(Theme.FONT_SMALL);
        store.setAlignmentX(Component.LEFT_ALIGNMENT);
        left.add(store);
        return left;
    }

    private JPanel buildForm(Color color) {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(Color.WHITE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(30, 46, 24, 46));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        JLabel title = Theme.title("Halaman Masuk " + role.label());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(title);
        JLabel subtitle = Theme.subtitle("Masukkan akun " + role.label().toLowerCase() + " Anda.");
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(Box.createVerticalStrut(4));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(24));

        form.add(label("Username"));
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        usernameField.setFont(Theme.FONT);
        usernameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER), BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        form.add(usernameField);
        form.add(Box.createVerticalStrut(14));

        form.add(label("Password"));
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        passwordField.setFont(Theme.FONT);
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER), BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        form.add(passwordField);
        form.add(Box.createVerticalStrut(10));

        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setFont(Theme.FONT_SMALL);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(errorLabel);
        form.add(Box.createVerticalStrut(12));

        loginButton = Theme.button("Masuk", color, Color.WHITE);
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        loginButton.addActionListener(e -> login());
        form.add(loginButton);
        form.add(Box.createVerticalStrut(10));

        JButton demo = Theme.secondary("Isi akun demo");
        demo.setAlignmentX(Component.LEFT_ALIGNMENT);
        demo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        demo.addActionListener(e -> {
            usernameField.setText(demoUser);
            passwordField.setText(demoPass);
            usernameField.requestFocusInWindow();
        });
        form.add(demo);
        form.add(Box.createVerticalStrut(18));
        JButton kembali = Theme.secondary("Kembali ke halaman peran");
        kembali.setAlignmentX(Component.LEFT_ALIGNMENT);
        kembali.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        kembali.addActionListener(e -> kembali());
        form.add(kembali);

        wrapper.add(form);
        return wrapper;
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.FONT_BOLD);
        label.setForeground(new Color(55, 65, 81));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 5, 0));
        return label;
    }

    private void login() {
        errorLabel.setText(" ");
        loginButton.setEnabled(false);
        try {
            Pengguna pengguna = ctx.auth.loginRole(usernameField.getText(), new String(passwordField.getPassword()), role);
            Session session = new Session(pengguna);
            if (role == Role.KASIR) {
                ctx.shiftService.shiftTerbuka(session).ifPresent(shift -> {
                    session.setShiftAktif(shift);
                    ctx.shiftService.muatShiftBerjalan(session);
                });
            }
            RoleFrame frame = buatFrame(session);
            dispose();
            launcher.setVisible(false);
            frame.setVisible(true);
        } catch (RuntimeException e) {
            errorLabel.setText(e.getMessage() == null ? "Login gagal." : e.getMessage());
        } finally {
            loginButton.setEnabled(true);
        }
    }

    protected abstract RoleFrame buatFrame(Session session);

    private void kembali() {
        dispose();
        launcher.tampilkanLagi();
    }
}
