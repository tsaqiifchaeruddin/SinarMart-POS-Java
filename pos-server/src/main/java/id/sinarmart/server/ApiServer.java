package id.sinarmart.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import id.sinarmart.common.dto.ReturPayload;
import id.sinarmart.common.dto.ServerDocument;
import id.sinarmart.common.dto.ServerLogRow;
import id.sinarmart.common.dto.SyncResponse;
import id.sinarmart.common.dto.TransaksiPayload;
import id.sinarmart.common.util.Json;
import id.sinarmart.common.util.TimeUtil;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class ApiServer {
    private final int port;
    private final String apiKey;
    private final DocumentRepository repository;
    private final ServerDatabase database;
    private HttpServer server;
    private Consumer<String> logConsumer = message -> System.out.println(message);

    public ApiServer(int port, String apiKey, DocumentRepository repository, ServerDatabase database) {
        this.port = port;
        this.apiKey = apiKey;
        this.repository = repository;
        this.database = database;
    }

    public void setLogConsumer(Consumer<String> consumer) {
        this.logConsumer = consumer == null ? message -> System.out.println(message) : consumer;
    }

    public synchronized void start() throws IOException {
        if (server != null) {
            return;
        }
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/health", this::health);
        server.createContext("/api/transaksi", this::transaksi);
        server.createContext("/api/retur", this::retur);
        server.createContext("/api/dokumen", this::dokumen);
        server.createContext("/api/logs", this::logs);
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        log("Server berjalan di port " + port + " (" + database.mode() + ").");
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
            log("Server dihentikan.");
        }
    }

    public synchronized boolean running() {
        return server != null;
    }

    private void health(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            send(exchange, 405, Json.toJson(new ErrorBody("Metode tidak didukung.")));
            return;
        }
        try {
            long count = repository.countDocuments();
            String body = "{\"status\":\"ok\",\"database\":\"" + database.mode()
                    + "\",\"documents\":" + count + ",\"time\":\"" + TimeUtil.formatDateTime(TimeUtil.now())
                    + "\"}";
            send(exchange, 200, body);
        } catch (Exception e) {
            send(exchange, 500, Json.toJson(new ErrorBody(e.getMessage())));
        }
    }

    private void transaksi(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            send(exchange, 405, Json.toJson(new ErrorBody("Metode tidak didukung.")));
            return;
        }
        if (!authorized(exchange)) {
            send(exchange, 401, Json.toJson(new ErrorBody("API key salah.")));
            return;
        }
        try {
            String body = readBody(exchange);
            TransaksiPayload payload = Json.fromJson(body, TransaksiPayload.class);
            if (payload == null || isBlank(payload.idempotencyKey) || isBlank(payload.nomor)
                    || payload.details == null || payload.details.isEmpty() || payload.pembayaran == null) {
                send(exchange, 400, Json.toJson(new ErrorBody("Payload transaksi tidak lengkap.")));
                return;
            }
            if (payload.total < 0) {
                send(exchange, 400, Json.toJson(new ErrorBody("Total transaksi tidak valid.")));
                return;
            }
            DocumentRepository.SaveResult result = repository.save("TRANSAKSI", payload.idempotencyKey,
                    payload.nomor, body);
            repository.log(payload.idempotencyKey, result.duplicate() ? "DUPLIKAT" : "DITERIMA",
                    payload.nomor + " total " + payload.total);
            SyncResponse response = response(result);
            if (simulateLoss(exchange)) {
                log("SIMULASI response loss untuk " + payload.nomor + " (data sudah tersimpan).");
                exchange.close();
                return;
            }
            send(exchange, 200, Json.toJson(response));
        } catch (Exception e) {
            repository.log(null, "ERROR", e.getMessage());
            send(exchange, 500, Json.toJson(new ErrorBody("Gagal memproses transaksi: " + e.getMessage())));
        }
    }

    private void retur(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            send(exchange, 405, Json.toJson(new ErrorBody("Metode tidak didukung.")));
            return;
        }
        if (!authorized(exchange)) {
            send(exchange, 401, Json.toJson(new ErrorBody("API key salah.")));
            return;
        }
        try {
            String body = readBody(exchange);
            ReturPayload payload = Json.fromJson(body, ReturPayload.class);
            if (payload == null || isBlank(payload.idempotencyKey) || isBlank(payload.nomor)
                    || isBlank(payload.trxNomor) || payload.details == null || payload.details.isEmpty()) {
                send(exchange, 400, Json.toJson(new ErrorBody("Payload retur tidak lengkap.")));
                return;
            }
            DocumentRepository.SaveResult result = repository.save("RETUR", payload.idempotencyKey,
                    payload.nomor, body);
            repository.log(payload.idempotencyKey, result.duplicate() ? "DUPLIKAT" : "DITERIMA",
                    payload.nomor + " refund " + payload.totalRefund);
            SyncResponse response = response(result);
            if (simulateLoss(exchange)) {
                log("SIMULASI response loss untuk " + payload.nomor + " (data sudah tersimpan).");
                exchange.close();
                return;
            }
            send(exchange, 200, Json.toJson(response));
        } catch (Exception e) {
            repository.log(null, "ERROR", e.getMessage());
            send(exchange, 500, Json.toJson(new ErrorBody("Gagal memproses retur: " + e.getMessage())));
        }
    }

    private void dokumen(HttpExchange exchange) throws IOException {
        if (!authorized(exchange)) {
            send(exchange, 401, Json.toJson(new ErrorBody("API key salah.")));
            return;
        }
        try {
            List<ServerDocument> docs = repository.recentDocuments(limit(exchange, 50));
            send(exchange, 200, Json.toJson(docs));
        } catch (Exception e) {
            send(exchange, 500, Json.toJson(new ErrorBody(e.getMessage())));
        }
    }

    private void logs(HttpExchange exchange) throws IOException {
        if (!authorized(exchange)) {
            send(exchange, 401, Json.toJson(new ErrorBody("API key salah.")));
            return;
        }
        try {
            List<ServerLogRow> logs = repository.recentLogs(limit(exchange, 100));
            send(exchange, 200, Json.toJson(logs));
        } catch (Exception e) {
            send(exchange, 500, Json.toJson(new ErrorBody(e.getMessage())));
        }
    }

    private SyncResponse response(DocumentRepository.SaveResult result) {
        SyncResponse response = new SyncResponse();
        response.accepted = true;
        response.duplicate = result.duplicate();
        response.serverId = String.valueOf(result.document().id);
        response.referenceNumber = result.document().referenceNumber;
        response.message = result.duplicate()
                ? "Dokumen sudah pernah diterima; data lama dikembalikan."
                : "Dokumen diterima.";
        response.receivedAt = result.document().receivedAt;
        return response;
    }

    private boolean authorized(HttpExchange exchange) {
        String key = exchange.getRequestHeaders().getFirst("X-API-Key");
        return apiKey != null && apiKey.equals(key);
    }

    private boolean simulateLoss(HttpExchange exchange) {
        return "true".equalsIgnoreCase(exchange.getRequestHeaders().getFirst("X-Simulate-Response-Loss"));
    }

    private int limit(HttpExchange exchange, int fallback) {
        String query = exchange.getRequestURI().getQuery();
        if (query == null) {
            return fallback;
        }
        for (String part : query.split("&")) {
            String[] kv = part.split("=", 2);
            if (kv.length == 2 && "limit".equals(kv[0])) {
                try {
                    return Math.min(500, Math.max(1, Integer.parseInt(kv[1])));
                } catch (NumberFormatException ignored) {
                    return fallback;
                }
            }
        }
        return fallback;
    }

    private String readBody(HttpExchange exchange) throws IOException {
        try (InputStream in = exchange.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private void log(String message) {
        logConsumer.accept("[" + TimeUtil.formatDateTime(TimeUtil.now()) + "] " + message);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private record ErrorBody(String message) {
    }
}
