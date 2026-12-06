package id.sinarmart.client.ui.owner;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.model.Role;
import id.sinarmart.core.model.Pengguna;
import id.sinarmart.core.model.Session;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

public class PenggunaPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final DefaultTableModel model = Ui.model("Nama", "Username", "Role", "Aktif");
    private final JTable table = new JTable(model);
    private final List<Pengguna> data = new ArrayList<>();

    public PenggunaPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new javax.swing.BoxLayout(texts, javax.swing.BoxLayout.Y_AXIS));
        texts.add(Theme.title("Pengguna"));
        texts.add(Theme.subtitle("Hanya Pemilik yang dapat menambah akun dan mereset password."));
        heading.add(texts, BorderLayout.WEST);
        JButton tambah = Theme.primary("+ Tambah pengguna");
        tambah.addActionListener(e -> tambah());
        heading.add(tambah, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);
        Theme.styleTable(table);
        Ui.formatColumns(table, 240, 160, 140, 70);
        add(Theme.scroll(table), BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        footer.setOpaque(false);
        JButton reset = Theme.secondary("Reset password");
        reset.addActionListener(e -> reset());
        JButton aktif = Theme.secondary("Aktif / Nonaktif");
        aktif.addActionListener(e -> toggle());
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        footer.add(reset);
        footer.add(aktif);
        footer.add(refresh);
        add(footer, BorderLayout.SOUTH);
        refreshData();
    }

    @Override
    public void refreshData() {
        try {
            data.clear();
            data.addAll(ctx.auth.listUsers());
            model.setRowCount(0);
            for (Pengguna p : data) {
                model.addRow(new Object[]{p.getNama(), p.getUsername(), p.getRole().label(),
                        p.isAktif() ? "Aktif" : "Nonaktif"});
            }
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private Pengguna dipilih() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= data.size()) {
            Ui.error(this, "Pilih pengguna terlebih dahulu.");
            return null;
        }
        return data.get(row);
    }

    private void tambah() {
        JTextField nama = Theme.field(18);
        JTextField username = Theme.field(14);
        JPasswordField password = new JPasswordField(14);
        JComboBox<Role> role = new JComboBox<>(Role.values());
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Nama"), gbc);
        gbc.gridx = 1;
        panel.add(nama, gbc);
        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Username"), gbc);
        gbc.gridx = 1;
        panel.add(username, gbc);
        gbc.gridx = 0;
        gbc.gridy = 2;
        panel.add(new JLabel("Password (min 6)"), gbc);
        gbc.gridx = 1;
        panel.add(password, gbc);
        gbc.gridx = 0;
        gbc.gridy = 3;
        panel.add(new JLabel("Role"), gbc);
        gbc.gridx = 1;
        panel.add(role, gbc);
        if (JOptionPane.showConfirmDialog(this, panel, "Tambah Pengguna",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            ctx.auth.createUser(session, username.getText(), new String(password.getPassword()),
                    nama.getText(), (Role) role.getSelectedItem());
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void reset() {
        Pengguna p = dipilih();
        if (p == null) {
            return;
        }
        String pass = JOptionPane.showInputDialog(this, "Password baru untuk " + p.getUsername() + ":",
                "Reset Password", JOptionPane.QUESTION_MESSAGE);
        if (pass == null) {
            return;
        }
        try {
            ctx.auth.resetPassword(session, p.getId(), pass);
            Ui.sukses(this, "Password berhasil direset.");
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void toggle() {
        Pengguna p = dipilih();
        if (p == null) {
            return;
        }
        if (!Ui.konfirmasi(this, (p.isAktif() ? "Nonaktifkan " : "Aktifkan ") + p.getNama() + "?")) {
            return;
        }
        try {
            ctx.auth.setAktif(session, p.getId(), !p.isAktif());
            refreshData();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }
}
