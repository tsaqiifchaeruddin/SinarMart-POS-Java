package id.sinarmart.client.ui.login;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.LauncherFrame;
import id.sinarmart.client.ui.RoleFrame;
import id.sinarmart.client.ui.admin.AdminFrame;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.common.model.Role;
import id.sinarmart.core.model.Session;

public class AdminLoginFrame extends BaseLoginFrame {
    public AdminLoginFrame(AppContext ctx, LauncherFrame launcher) {
        super(ctx, launcher, Role.ADMIN_GUDANG, "Admin Gudang",
                "Masuk untuk mengelola barang, stok, harga, dan penerimaan pemasok.",
                Theme.WARNING, "A", "gudang1", "gudang123");
    }

    @Override
    protected RoleFrame buatFrame(Session session) {
        return new AdminFrame(ctx, session, launcher);
    }
}
