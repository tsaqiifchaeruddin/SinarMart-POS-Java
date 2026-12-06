package id.sinarmart.server;

import com.formdev.flatlaf.FlatLightLaf;
import id.sinarmart.common.util.AppConfig;
import id.sinarmart.common.util.TimeUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ServerFrame extends JFrame {
    private final AppConfig config;
    private final JTextField portField = new JTextField(8);
    private final JLabel statusLabel = new JLabel("Berhenti");
    private final JTextArea logArea = new JTextArea();
    private final JButton startButton = new JButton("Mulai Server");
    private final JButton stopButton = new JButton("Hentikan");
    private ApiServer apiServer;
    private ServerDatabase database;

    public ServerFrame(AppConfig config) {
        super("Sinar Mart - Server Sinkronisasi");
        this.config = config;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(760, 520));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(20, 83, 45));
        header.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        JLabel title = new JLabel("SERVER SINKRONISASI");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        JLabel subtitle = new JLabel("Sinar Mart POS - penerimaan dokumen dari kasir");
        subtitle.setForeground(new Color(209, 250, 229));
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 24, 12, 24));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(new JLabel("Port"), gbc);
        gbc.gridx = 1;
        portField.setText(String.valueOf(config.getInt("server.port", 8080)));
        form.add(portField, gbc);
        gbc.gridx = 2;
        statusLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        statusLabel.setForeground(new Color(185, 28, 28));
        form.add(statusLabel, gbc);
        gbc.gridx = 3;
        form.add(Box.createHorizontalStrut(12), gbc);
        gbc.gridx = 4;
        form.add(startButton, gbc);
        gbc.gridx = 5;
        form.add(stopButton, gbc);
        gbc.gridx = 6;
        JLabel dbLabel = new JLabel();
        dbLabel.setText("DB: " + (config.get("db.server.mode", "mysql").equalsIgnoreCase("sqlite")
                ? "SQLite demo" : config.get("db.mysql.url", "MySQL")));
        dbLabel.setForeground(new Color(107, 114, 128));
        dbLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        form.add(dbLabel, gbc);
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 7;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        JLabel hint = new JLabel("Jalankan MySQL, lalu klik Mulai. Mode SQLite dapat diaktifkan di config/application.properties.");
        hint.setForeground(new Color(107, 114, 128));
        form.add(hint, gbc);

        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        logArea.setBackground(new Color(17, 24, 39));
        logArea.setForeground(new Color(209, 250, 229));
        logArea.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createEmptyBorder(0, 24, 20, 24));

        add(header, BorderLayout.NORTH);
        JPanel center = new JPanel(new BorderLayout());
        center.add(form, BorderLayout.NORTH);
        center.add(scroll, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        startButton.addActionListener(e -> startServer());
        stopButton.addActionListener(e -> stopServer());
        stopButton.setEnabled(false);
        log("Siap. Konfigurasi: " + config.file().toAbsolutePath());
    }

    private void startServer() {
        if (apiServer != null && apiServer.running()) {
            return;
        }
        try {
            int port = Integer.parseInt(portField.getText().trim());
            String mode = config.get("db.server.mode", "mysql");
            String url;
            if ("sqlite".equalsIgnoreCase(mode)) {
                Files.createDirectories(Path.of("data"));
                url = "jdbc:sqlite:data/server.db";
            } else {
                url = config.get("db.mysql.url", AppConfig.DEFAULT_MYSQL_URL);
            }
            database = new ServerDatabase(url, config.get("db.mysql.user", "root"),
                    config.get("db.mysql.password", ""));
            database.initSchema();
            DocumentRepository repository = new DocumentRepository(database);
            apiServer = new ApiServer(port, config.get("server.apiKey", AppConfig.DEFAULT_API_KEY), repository, database);
            apiServer.setLogConsumer(this::log);
            apiServer.start();
            startButton.setEnabled(false);
            stopButton.setEnabled(true);
            statusLabel.setText("Berjalan");
            statusLabel.setForeground(new Color(21, 128, 61));
        } catch (Exception e) {
            log("GAGAL: " + e.getMessage());
            statusLabel.setText("Gagal");
            statusLabel.setForeground(new Color(185, 28, 28));
        }
    }

    private void stopServer() {
        if (apiServer != null) {
            apiServer.stop();
            apiServer = null;
        }
        startButton.setEnabled(true);
        stopButton.setEnabled(false);
        statusLabel.setText("Berhenti");
        statusLabel.setForeground(new Color(185, 28, 28));
    }

    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + TimeUtil.formatDateTime(TimeUtil.now()) + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    public static void main(String[] args) {
        AppConfig config = AppConfig.load();
        if (args.length > 0 && "--headless".equalsIgnoreCase(args[0])) {
            ServerApp.runHeadless(config);
            return;
        }
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new ServerFrame(config).setVisible(true));
    }
}
