package id.sinarmart.client.net;

import id.sinarmart.common.dto.ReturPayload;
import id.sinarmart.common.dto.SyncResponse;
import id.sinarmart.common.dto.TransaksiPayload;
import id.sinarmart.common.error.SyncException;
import id.sinarmart.common.util.AppConfig;
import id.sinarmart.common.util.Json;
import id.sinarmart.core.service.ServerGateway;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class HttpServerGateway implements ServerGateway {
    private final AppConfig config;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    public HttpServerGateway(AppConfig config) {
        this.config = config;
    }

    @Override
    public boolean online() {
        if (config.getBoolean("sync.forceOffline", false)) {
            return false;
        }
        try {
            HttpRequest request = baseRequest("/api/health").GET().timeout(Duration.ofSeconds(3)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public SyncResponse kirimTransaksi(TransaksiPayload payload) throws Exception {
        return post("/api/transaksi", Json.toJson(payload));
    }

    @Override
    public SyncResponse kirimRetur(ReturPayload payload) throws Exception {
        return post("/api/retur", Json.toJson(payload));
    }

    private SyncResponse post(String path, String body) throws Exception {
        if (config.getBoolean("sync.forceOffline", false)) {
            throw new SyncException("Mode offline dipaksa.");
        }
        HttpRequest.Builder builder = baseRequest(path)
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .timeout(Duration.ofSeconds(8));
        if (config.getBoolean("sync.simulateResponseLoss", false)) {
            builder.header("X-Simulate-Response-Loss", "true");
        }
        HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new SyncException("Server merespons HTTP " + response.statusCode() + ": " + response.body());
        }
        SyncResponse result = Json.fromJson(response.body(), SyncResponse.class);
        if (result == null) {
            throw new SyncException("Respons server tidak dapat dibaca.");
        }
        return result;
    }

    private HttpRequest.Builder baseRequest(String path) {
        String base = config.get("server.url", AppConfig.DEFAULT_SERVER_URL);
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return HttpRequest.newBuilder()
                .uri(URI.create(base + path))
                .header("X-API-Key", config.get("server.apiKey", AppConfig.DEFAULT_API_KEY));
    }
}
