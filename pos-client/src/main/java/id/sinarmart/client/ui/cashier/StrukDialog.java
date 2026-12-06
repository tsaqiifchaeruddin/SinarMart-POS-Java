package id.sinarmart.client.ui.cashier;

import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.nio.file.Files;
import java.nio.file.Path;

public class StrukDialog extends JDialog {
    private final Path path;

    public StrukDialog(java.awt.Window owner, String title, String content, Path path) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        this.path = path;
        setSize(430, 620);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        JTextArea area = new JTextArea(content);
        area.setEditable(false);
        area.setFont(Theme.FONT_MONO);
        area.setBackground(new Color(255, 253, 246));
        area.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setBackground(Color.WHITE);
        JLabel info = new JLabel(path == null ? "Pratinjau" : path.getFileName().toString());
        info.setFont(Theme.FONT_SMALL);
        info.setForeground(Theme.MUTED);
        JButton tutup = Theme.secondary("Tutup");
        tutup.addActionListener(e -> dispose());
        JButton buka = Theme.primary("Buka file");
        buka.addActionListener(e -> {
            try {
                if (path != null && Files.exists(path) && Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(path.toFile());
                } else {
                    Ui.info(this, "File struk tidak ditemukan.");
                }
            } catch (Exception ex) {
                Ui.exception(this, ex);
            }
        });
        footer.add(info);
        footer.add(tutup);
        footer.add(buka);
        add(footer, BorderLayout.SOUTH);
    }
}
