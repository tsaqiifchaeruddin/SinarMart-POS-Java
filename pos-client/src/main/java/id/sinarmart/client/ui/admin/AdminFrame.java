package id.sinarmart.client.ui.admin;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.DashboardPanel;
import id.sinarmart.client.ui.LauncherFrame;
import id.sinarmart.client.ui.RoleFrame;
import id.sinarmart.client.ui.common.AuditPanel;
import id.sinarmart.client.ui.common.BarangPanel;
import id.sinarmart.client.ui.common.PengadaanPanel;
import id.sinarmart.client.ui.common.StokPanel;
import id.sinarmart.client.ui.common.SyncPanel;
import id.sinarmart.core.model.Session;

public class AdminFrame extends RoleFrame {
    public AdminFrame(AppContext ctx, Session session, LauncherFrame launcher) {
        super(ctx, session, launcher);
        finishMenus();
    }

    @Override
    protected void buildMenus() {
        addMenu("dashboard", "  Dashboard", new DashboardPanel(ctx, session));
        addMenu("barang", "  Master Barang", new BarangPanel(ctx, session));
        addMenu("stok", "  Stok", new StokPanel(ctx, session));
        addMenu("pengadaan", "  Pengadaan", new PengadaanPanel(ctx, session, false));
        addMenu("audit", "  Audit Log", new AuditPanel(ctx));
        addMenu("sinkron", "  Sinkronisasi", new SyncPanel(ctx));
    }
}
