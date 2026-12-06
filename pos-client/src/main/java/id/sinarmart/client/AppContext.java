package id.sinarmart.client;

import id.sinarmart.client.net.HttpServerGateway;
import id.sinarmart.client.net.SyncScheduler;
import id.sinarmart.common.util.AppConfig;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.repo.AuditRepository;
import id.sinarmart.core.repo.BarangRepository;
import id.sinarmart.core.repo.OutboxRepository;
import id.sinarmart.core.repo.ProcurementRepository;
import id.sinarmart.core.repo.ReturRepository;
import id.sinarmart.core.repo.SettingsRepository;
import id.sinarmart.core.repo.ShiftRepository;
import id.sinarmart.core.repo.TransaksiRepository;
import id.sinarmart.core.repo.UserRepository;
import id.sinarmart.core.seed.Seeder;
import id.sinarmart.core.service.AuthService;
import id.sinarmart.core.service.BarangService;
import id.sinarmart.core.service.ProcurementService;
import id.sinarmart.core.service.ReportService;
import id.sinarmart.core.service.ReturService;
import id.sinarmart.core.service.SettingsService;
import id.sinarmart.core.service.ShiftService;
import id.sinarmart.core.service.StrukService;
import id.sinarmart.core.service.SyncService;
import id.sinarmart.core.service.TransaksiService;

import java.nio.file.Path;

/** Wadah service aplikasi desktop. Satu instance per proses kasir. */
public final class AppContext {
    public final AppConfig config;
    public final Database db;
    public final UserRepository userRepo = new UserRepository();
    public final BarangRepository barangRepo = new BarangRepository();
    public final TransaksiRepository transaksiRepo = new TransaksiRepository();
    public final ShiftRepository shiftRepo = new ShiftRepository();
    public final ReturRepository returRepo = new ReturRepository();
    public final ProcurementRepository procurementRepo = new ProcurementRepository();
    public final OutboxRepository outboxRepo = new OutboxRepository();
    public final SettingsRepository settingsRepo = new SettingsRepository();
    public final AuditRepository auditRepo = new AuditRepository();

    public final AuthService auth;
    public final BarangService barangService;
    public final ShiftService shiftService;
    public final TransaksiService transaksiService;
    public final ReturService returService;
    public final ProcurementService procurementService;
    public final ReportService reportService;
    public final SettingsService settingsService;
    public final StrukService strukService;
    public final SyncService syncService;
    public final Seeder seeder;
    public final SyncScheduler syncScheduler;
    public final HttpServerGateway gateway;

    private AppContext(AppConfig config, Database db) {
        this.config = config;
        this.db = db;
        this.auth = new AuthService(db, userRepo, auditRepo);
        this.barangService = new BarangService(db, barangRepo, auditRepo, auth);
        this.shiftService = new ShiftService(db, shiftRepo, auditRepo, auth);
        Path outbox = config.outboxDir();
        this.transaksiService = new TransaksiService(db, barangRepo, transaksiRepo, shiftRepo, outboxRepo,
                settingsRepo, auditRepo, auth, outbox);
        this.returService = new ReturService(db, returRepo, transaksiRepo, barangRepo, shiftRepo, outboxRepo,
                auditRepo, auth, outbox);
        this.procurementService = new ProcurementService(db, procurementRepo, barangRepo, auditRepo, auth);
        this.reportService = new ReportService(db, transaksiRepo, returRepo, barangRepo, shiftRepo);
        this.settingsService = new SettingsService(db, settingsRepo, auditRepo);
        this.strukService = new StrukService(db, settingsRepo, auditRepo);
        this.gateway = new HttpServerGateway(config);
        this.syncService = new SyncService(db, outboxRepo, transaksiRepo, returRepo, gateway);
        this.syncScheduler = new SyncScheduler(syncService, config);
        this.seeder = new Seeder(db, userRepo, barangRepo, settingsRepo);
    }

    public static AppContext create(AppConfig config) {
        config.dataDir();
        config.outboxDir();
        config.receiptDir();
        Database db = new Database(config.get("db.sqlite.url", AppConfig.DEFAULT_SQLITE_URL));
        db.initSchema();
        AppContext context = new AppContext(config, db);
        context.seeder.seedIfEmpty();
        context.syncScheduler.start();
        return context;
    }

    public void close() {
        syncScheduler.stop();
    }
}
