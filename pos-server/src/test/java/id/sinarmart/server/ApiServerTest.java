package id.sinarmart.server;

import id.sinarmart.common.dto.SyncResponse;
import id.sinarmart.common.util.AppConfig;
import id.sinarmart.common.util.Json;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ApiServerTest {
    @TempDir
    Path tempDir;
    ServerDatabase db;
    DocumentRepository repository;
    ApiServer server;
    int port;
    HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void setUp() throws Exception {
        db = new ServerDatabase("jdbc:sqlite:" + tempDir.resolve("server.db"), "", "");
        db.initSchema();
        repository = new DocumentRepository(db);
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        server = new ApiServer(port, AppConfig.DEFAULT_API_KEY, repository, db);
        server.start();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    private HttpResponse<String> post(String path, String body, String idempotencyKey, boolean loss) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .header("X-API-Key", AppConfig.DEFAULT_API_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (loss) {
            builder.header("X-Simulate-Response-Loss", "true");
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String transaksiBody(String key, String nomor) {
        return "{\"idempotencyKey\":\"" + key + "\",\"nomor\":\"" + nomor
                + "\",\"total\":1000,\"details\":[{\"kodeBarang\":\"A\",\"qty\":1}],"
                + "\"pembayaran\":{\"metode\":\"TUNAI\",\"nominal\":1000}}";
    }

    @Test
    void dokumenDisimpanSekaliMeskiDikirimDuaKali() throws Exception {
        String body = transaksiBody("key-1", "TRX-1");
        HttpResponse<String> first = post("/api/transaksi", body, "key-1", false);
        assertEquals(200, first.statusCode());
        SyncResponse r1 = Json.fromJson(first.body(), SyncResponse.class);
        assertTrue(r1.accepted);
        assertFalse(r1.duplicate);

        HttpResponse<String> second = post("/api/transaksi", body, "key-1", false);
        assertEquals(200, second.statusCode());
        SyncResponse r2 = Json.fromJson(second.body(), SyncResponse.class);
        assertTrue(r2.accepted);
        assertTrue(r2.duplicate);
        assertEquals(r1.serverId, r2.serverId);
        assertEquals(1, repository.countDocuments());
    }

    @Test
    void kehilanganResponsTidakMenggandakanData() throws Exception {
        String key = "key-loss";
        String body = transaksiBody(key, "TRX-LOSS");
        assertThrows(IOException.class, () -> post("/api/transaksi", body, key, true));
        HttpResponse<String> retry = post("/api/transaksi", body, key, false);
        assertEquals(200, retry.statusCode());
        SyncResponse response = Json.fromJson(retry.body(), SyncResponse.class);
        assertTrue(response.duplicate);
        assertEquals(1, repository.countDocuments());
    }

    @Test
    void healthDanDokumenMemakaiApiKey() throws Exception {
        HttpResponse<String> health = client.send(HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/health")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, health.statusCode());
        assertTrue(health.body().contains("\"status\":\"ok\""));

        post("/api/transaksi", transaksiBody("key-2", "TRX-2"), "key-2", false);
        HttpResponse<String> docs = client.send(HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/dokumen"))
                .header("X-API-Key", AppConfig.DEFAULT_API_KEY).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, docs.statusCode());
        assertTrue(docs.body().contains("TRX-2"));

        HttpResponse<String> unauthorized = client.send(HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/dokumen")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(401, unauthorized.statusCode());
    }
}
