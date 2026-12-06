package id.sinarmart.client.ui.cashier;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.DashboardPanel;
import id.sinarmart.client.ui.LauncherFrame;
import id.sinarmart.client.ui.RoleFrame;
import id.sinarmart.client.ui.common.SyncPanel;
import id.sinarmart.core.model.Session;

public class CashierFrame extends RoleFrame {
    public CashierFrame(AppContext ctx, Session session, LauncherFrame launcher) {
        super(ctx, session, launcher);
        finishMenus();
    }

    @Override
    protected void buildMenus() {
        addMenu("dashboard", "  Dashboard", new DashboardPanel(ctx, session));
        addMenu("shift", "  Shift Kasir", new ShiftPanel(ctx, session));
        addMenu("pos", "  Transaksi / POS", new PosPanel(ctx, session));
        addMenu("riwayat", "  Riwayat & Struk", new RiwayatPanel(ctx, session));
        addMenu("retur", "  Retur Penjualan", new ReturPanel(ctx, session));
        addMenu("tutup", "  Tutup Shift", new TutupShiftPanel(ctx, session));
        addMenu("sinkron", "  Sinkronisasi", new SyncPanel(ctx));
    }
}
