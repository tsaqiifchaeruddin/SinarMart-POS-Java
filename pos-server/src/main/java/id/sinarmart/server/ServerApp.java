package id.sinarmart.server;

import id.sinarmart.common.util.AppConfig;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ServerApp {
    private ServerApp() {
    }

    public static void main(String[] args) {
        AppConfig config = AppConfig.load();
        if (args.length > 0 && "--headless".equalsIgnoreCase(args[0])) {
            runHeadless(config);
            return;
        }
        ServerFrame.main(args);
    }

    /** Mode server tanpa Swing, cocok untuk server Linux/CI. */
    public static void runHeadless(AppConfig config) {
        try {
            String mode = config.get("db.server.mode", "mysql");
            String url = "sqlite".equalsIgnoreCase(mode)
                    ? "jdbc:sqlite:data/server.db"
                    : config.get("db.mysql.url", AppConfig.DEFAULT_MYSQL_URL);
            Files.createDirectories(Path.of("data"));
            ServerDatabase database = new ServerDatabase(url, config.get("db.mysql.user", "root"),
                    config.get("db.mysql.password", ""));
            database.initSchema();
            ApiServer server = new ApiServer(config.getInt("server.port", 8080),
                    config.get("server.apiKey", AppConfig.DEFAULT_API_KEY),
                    new DocumentRepository(database), database);
            server.start();
            System.out.println("Sinar Mart server berjalan di port " + config.getInt("server.port", 8080)
                    + " (" + database.mode() + "). Tekan Ctrl+C untuk berhenti.");
            Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
            Thread.currentThread().join();
        } catch (Exception e) {
            System.err.println("Server gagal: " + e.getMessage());
            System.exit(1);
        }
    }
}
