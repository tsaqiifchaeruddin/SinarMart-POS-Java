package id.sinarmart.core.service;

import id.sinarmart.common.dto.ReturPayload;
import id.sinarmart.common.dto.SyncResponse;
import id.sinarmart.common.dto.TransaksiPayload;
import id.sinarmart.common.model.JenisDokumen;
import id.sinarmart.common.model.StatusSync;
import id.sinarmart.common.util.Json;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.model.OutboxItem;
import id.sinarmart.core.repo.OutboxRepository;
import id.sinarmart.core.repo.ReturRepository;
import id.sinarmart.core.repo.TransaksiRepository;

import java.time.LocalDateTime;
import java.util.List;

public class SyncService {
    private final Database db;
    private final OutboxRepository outboxRepo;
    private final TransaksiRepository transaksiRepo;
    private final ReturRepository returRepo;
    private final ServerGateway gateway;

    public SyncService(Database db, OutboxRepository outboxRepo, TransaksiRepository transaksiRepo,
                       ReturRepository returRepo, ServerGateway gateway) {
        this.db = db;
        this.outboxRepo = outboxRepo;
        this.transaksiRepo = transaksiRepo;
        this.returRepo = returRepo;
        this.gateway = gateway;
    }

    public boolean online() {
        try {
            return gateway.online();
        } catch (Exception e) {
            return false;
        }
    }

    public SyncReport proses() {
        List<OutboxItem> items = db.read(connection -> outboxRepo.findReady(connection, TimeUtil.now(), 20));
        SyncReport report = new SyncReport();
        for (OutboxItem item : items) {
            try {
                SyncResponse response = item.getJenis() == JenisDokumen.TRANSAKSI
                        ? gateway.kirimTransaksi(Json.fromJson(item.getPayload(), TransaksiPayload.class))
                        : gateway.kirimRetur(Json.fromJson(item.getPayload(), ReturPayload.class));
                if (response != null && response.accepted) {
                    db.inTransaction(connection -> {
                        outboxRepo.markSent(connection, item.getId());
                        if (item.getJenis() == JenisDokumen.TRANSAKSI) {
                            transaksiRepo.updateSyncStatus(connection, item.getRefId(), StatusSync.TERKIRIM);
                        } else {
                            returRepo.updateSyncStatus(connection, item.getRefId(), StatusSync.TERKIRIM);
                        }
                        return null;
                    });
                    report.terkirim++;
                } else {
                    gagal(item, response == null ? "Respons server kosong." : response.message);
                    report.gagal++;
                }
            } catch (Exception e) {
                gagal(item, e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
                report.gagal++;
            }
        }
        report.sisa = pendingCount();
        return report;
    }

    private void gagal(OutboxItem item, String message) {
        int attempts = item.getAttempts() + 1;
        long delayDetik = Math.min(60, 5L * attempts);
        LocalDateTime next = TimeUtil.now().plusSeconds(delayDetik);
        db.inTransaction(connection -> {
            outboxRepo.markFailed(connection, item.getId(), attempts, message, next);
            if (item.getJenis() == JenisDokumen.TRANSAKSI) {
                transaksiRepo.updateSyncStatus(connection, item.getRefId(), StatusSync.GAGAL);
            } else {
                returRepo.updateSyncStatus(connection, item.getRefId(), StatusSync.GAGAL);
            }
            return null;
        });
    }

    public int pendingCount() {
        return db.read(outboxRepo::countPending);
    }

    public List<OutboxItem> semuaAntrean() {
        return db.read(outboxRepo::findAll);
    }

    public static class SyncReport {
        public int terkirim;
        public int gagal;
        public int sisa;

        public String ringkasan() {
            return "Terkirim " + terkirim + ", gagal " + gagal + ", sisa antrean " + sisa + ".";
        }
    }
}
