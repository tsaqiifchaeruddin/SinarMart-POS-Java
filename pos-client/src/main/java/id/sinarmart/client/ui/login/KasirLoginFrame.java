package id.sinarmart.client.ui.login;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.LauncherFrame;
import id.sinarmart.client.ui.RoleFrame;
import id.sinarmart.client.ui.cashier.CashierFrame;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.common.model.Role;
import id.sinarmart.core.model.Session;

public class KasirLoginFrame extends BaseLoginFrame {
    public KasirLoginFrame(AppContext ctx, LauncherFrame launcher) {
        super(ctx, launcher, Role.KASIR, "Kasir",
                "Masuk untuk melayani penjualan, pembayaran, struk, dan retur.",
                Theme.INFO, "K", "kasir1", "kasir123");
    }

    @Override
    protected RoleFrame buatFrame(Session session) {
        return new CashierFrame(ctx, session, launcher);
    }
}
