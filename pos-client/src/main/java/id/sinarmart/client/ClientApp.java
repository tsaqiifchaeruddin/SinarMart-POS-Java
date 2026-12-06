package id.sinarmart.client;

import com.formdev.flatlaf.FlatLightLaf;
import id.sinarmart.client.ui.LauncherFrame;
import id.sinarmart.common.util.AppConfig;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Font;
import java.nio.file.Files;

public final class ClientApp {
    private ClientApp() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(new FlatLightLaf());
                UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
                AppConfig config = AppConfig.load();
                if (!Files.exists(config.file())) {
                    config.save();
                }
                AppContext context = AppContext.create(config);
                new LauncherFrame(context).setVisible(true);
            } catch (Throwable e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "Aplikasi gagal dimulai:\n" + e.getMessage(),
                        "Sinar Mart POS", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
