package id.sinarmart.client.ui.login;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.LauncherFrame;
import id.sinarmart.client.ui.RoleFrame;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.owner.OwnerFrame;
import id.sinarmart.common.model.Role;
import id.sinarmart.core.model.Session;

public class PemilikLoginFrame extends BaseLoginFrame {
    public PemilikLoginFrame(AppContext ctx, LauncherFrame launcher) {
        super(ctx, launcher, Role.PEMILIK, "Pemilik",
                "Masuk untuk memantau penjualan, stok, laporan, dan persetujuan.",
                Theme.PRIMARY_DARK, "P", "pemilik", "owner123");
    }

    @Override
    protected RoleFrame buatFrame(Session session) {
        return new OwnerFrame(ctx, session, launcher);
    }
}
