package id.sinarmart.client.net;

import id.sinarmart.common.util.AppConfig;
import id.sinarmart.core.service.SyncService;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Mengirim outbox di latar belakang tanpa memblokir EDT Swing. */
public class SyncScheduler {
    private final SyncService syncService;
    private final AppConfig config;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "sinarmart-sync");
        t.setDaemon(true);
        return t;
    });
    private final List<Consumer<SyncEvent>> listeners = new CopyOnWriteArrayList<>();

    public SyncScheduler(SyncService syncService, AppConfig config) {
        this.syncService = syncService;
        this.config = config;
    }

    public void start() {
        int seconds = Math.max(5, config.getInt("sync.intervalSeconds", 15));
        executor.scheduleWithFixedDelay(this::run, seconds, seconds, TimeUnit.SECONDS);
    }

    public void stop() {
        executor.shutdownNow();
    }

    public void trigger() {
        executor.execute(this::run);
    }

    public void addListener(Consumer<SyncEvent> listener) {
        listeners.add(listener);
    }

    private void run() {
        if (config.getBoolean("sync.forceOffline", false)) {
            notifyListeners(new SyncEvent(false, null, "Mode offline dipaksa."));
            return;
        }
        try {
            boolean online = syncService.online();
            if (!online) {
                notifyListeners(new SyncEvent(false, null, "Server tidak terjangkau."));
                return;
            }
            SyncService.SyncReport report = syncService.proses();
            notifyListeners(new SyncEvent(true, report, null));
        } catch (Exception e) {
            notifyListeners(new SyncEvent(false, null, e.getMessage()));
        }
    }

    private void notifyListeners(SyncEvent event) {
        for (Consumer<SyncEvent> listener : listeners) {
            try {
                listener.accept(event);
            } catch (RuntimeException ignored) {
            }
        }
    }

    public record SyncEvent(boolean online, SyncService.SyncReport report, String error) {
    }
}
