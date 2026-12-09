package id.sinarmart.client;

import id.sinarmart.client.ui.DashboardPanel;
import id.sinarmart.client.ui.common.AuditPanel;
import id.sinarmart.client.ui.common.BarangPanel;
import id.sinarmart.client.ui.common.PengadaanPanel;
import id.sinarmart.client.ui.common.StokPanel;
import id.sinarmart.client.ui.common.SyncPanel;
import id.sinarmart.client.ui.cashier.PosPanel;
import id.sinarmart.client.ui.cashier.ReturPanel;
import id.sinarmart.client.ui.cashier.RiwayatPanel;
import id.sinarmart.client.ui.cashier.ShiftPanel;
import id.sinarmart.client.ui.cashier.TutupShiftPanel;
import id.sinarmart.client.ui.owner.LaporanPanel;
import id.sinarmart.client.ui.owner.PengaturanPanel;
import id.sinarmart.client.ui.owner.PenggunaPanel;
import id.sinarmart.client.ui.owner.ReturApprovalPanel;
import id.sinarmart.client.ui.owner.RiwayatShiftPanel;
import id.sinarmart.common.util.AppConfig;
import id.sinarmart.core.model.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JPanel;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ClientPanelsTest {
    @TempDir
    Path tempDir;
    AppContext ctx;
    Session owner;
    Session kasir;
    Session admin;

    @BeforeAll
    static void headless() {
        System.setProperty("java.awt.headless", "true");
    }

    @BeforeEach
    void setUp() {
        Assumptions.assumeTrue(fontsAvailable(),
                "Lingkungan tanpa fontconfig/display; uji konstruksi panel dilewati.");
        AppConfig config = AppConfig.empty(tempDir.resolve("config.properties"));
        config.set("db.sqlite.url", "jdbc:sqlite:" + tempDir.resolve("client.db"));
        config.set("sync.forceOffline", "true");
        ctx = AppContext.create(config);
        owner = new Session(ctx.auth.login("pemilik", "owner123"));
        kasir = new Session(ctx.auth.login("kasir1", "kasir123"));
        admin = new Session(ctx.auth.login("gudang1", "gudang123"));
        ctx.shiftService.bukaShift(kasir, 100_000);
    }

    @AfterEach
    void tearDown() {
        if (ctx != null) {
            ctx.close();
        }
    }

    private boolean fontsAvailable() {
        try {
            new javax.swing.JLabel("uji").getFontMetrics(
                    new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 12));
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    @Test
    void semuaPanelUtamaDapatDibangunDanMemuatData() {
        assertNotNull(new DashboardPanel(ctx, owner));
        assertNotNull(new DashboardPanel(ctx, kasir));
        assertNotNull(new DashboardPanel(ctx, admin));
        assertNotNull(new BarangPanel(ctx, owner));
        assertNotNull(new StokPanel(ctx, admin));
        assertNotNull(new PengadaanPanel(ctx, admin, false));
        assertNotNull(new PengadaanPanel(ctx, owner, true));
        assertNotNull(new ReturApprovalPanel(ctx, owner));
        assertNotNull(new LaporanPanel(ctx));
        assertNotNull(new RiwayatShiftPanel(ctx, owner));
        assertNotNull(new PenggunaPanel(ctx, owner));
        assertNotNull(new PengaturanPanel(ctx, owner));
        assertNotNull(new AuditPanel(ctx));
        assertNotNull(new SyncPanel(ctx));
        assertNotNull(new ShiftPanel(ctx, kasir));
        assertNotNull(new PosPanel(ctx, kasir));
        assertNotNull(new RiwayatPanel(ctx, kasir));
        assertNotNull(new ReturPanel(ctx, kasir));
        assertNotNull(new TutupShiftPanel(ctx, kasir));
    }
}
