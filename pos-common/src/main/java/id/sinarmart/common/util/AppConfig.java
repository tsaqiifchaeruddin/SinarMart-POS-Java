package id.sinarmart.common.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Konfigurasi teknis aplikasi. Tidak menyimpan data bisnis.
 * File default: config/application.properties (relatif terhadap folder kerja).
 */
public final class AppConfig {
    public static final String DEFAULT_API_KEY = "sinarmart-secret-2026";
    public static final String DEFAULT_SERVER_URL = "http://localhost:8080";
    public static final String DEFAULT_SQLITE_URL = "jdbc:sqlite:data/sinarmart.db";
    public static final String DEFAULT_MYSQL_URL =
            "jdbc:mysql://localhost:3306/sinarmart_server?createDatabaseIfNotExist=true"
                    + "&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta"
                    + "&characterEncoding=UTF-8";

    private final Properties properties = new Properties();
    private final Path file;

    private AppConfig(Path file) {
        this.file = file;
    }

    public static AppConfig load() {
        return load(Path.of("config", "application.properties"));
    }

    public static AppConfig load(Path file) {
        AppConfig config = new AppConfig(file);
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                config.properties.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Tidak bisa membaca konfigurasi: " + file, e);
            }
        }
        config.applyDefaults();
        return config;
    }

    public static AppConfig empty(Path file) {
        AppConfig config = new AppConfig(file);
        config.applyDefaults();
        return config;
    }

    private void applyDefaults() {
        properties.putIfAbsent("server.url", DEFAULT_SERVER_URL);
        properties.putIfAbsent("server.port", "8080");
        properties.putIfAbsent("server.apiKey", DEFAULT_API_KEY);
        properties.putIfAbsent("db.sqlite.url", DEFAULT_SQLITE_URL);
        properties.putIfAbsent("db.mysql.url", DEFAULT_MYSQL_URL);
        properties.putIfAbsent("db.mysql.user", "root");
        properties.putIfAbsent("db.mysql.password", "");
        properties.putIfAbsent("db.server.mode", "mysql");
        properties.putIfAbsent("sync.forceOffline", "false");
        properties.putIfAbsent("sync.intervalSeconds", "15");
        properties.putIfAbsent("sync.simulateResponseLoss", "false");
        properties.putIfAbsent("app.name", "Sinar Mart POS");
        properties.putIfAbsent("app.version", "1.1.0");
    }

    public String get(String key) {
        return get(key, null);
    }

    /**
     * Nilai dapat ditimpa dengan -Dsinarmart.&lt;key&gt; atau environment
     * SINARMART_&lt;KEY&gt;, misalnya -Dsinarmart.db.server.mode=sqlite.
     */
    public String get(String key, String fallback) {
        String override = System.getProperty("sinarmart." + key);
        if (override == null) {
            override = System.getenv("SINARMART_" + key.toUpperCase().replace('.', '_').replace('-', '_'));
        }
        return override != null ? override : properties.getProperty(key, fallback);
    }

    public int getInt(String key, int fallback) {
        try {
            return Integer.parseInt(get(key, String.valueOf(fallback)).trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public boolean getBoolean(String key, boolean fallback) {
        return Boolean.parseBoolean(get(key, String.valueOf(fallback)).trim());
    }

    public void set(String key, String value) {
        if (value == null) {
            properties.remove(key);
        } else {
            properties.setProperty(key, value);
        }
    }

    public void save() {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "Sinar Mart POS configuration");
            }
        } catch (IOException e) {
            throw new IllegalStateException("Tidak bisa menyimpan konfigurasi: " + file, e);
        }
    }

    public Path file() {
        return file;
    }

    public Path dataDir() {
        return ensureDir(Path.of("data"));
    }

    public Path receiptDir() {
        return ensureDir(Path.of("receipts"));
    }

    public Path outboxDir() {
        return ensureDir(Path.of("outbox"));
    }

    public Path logDir() {
        return ensureDir(Path.of("logs"));
    }

    public static Path ensureDir(Path path) {
        try {
            Files.createDirectories(path);
        } catch (IOException e) {
            throw new IllegalStateException("Tidak bisa membuat folder: " + path, e);
        }
        return path;
    }
}
