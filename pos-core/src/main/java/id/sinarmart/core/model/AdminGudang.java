package id.sinarmart.core.model;

import id.sinarmart.common.model.Role;

public class AdminGudang extends Pengguna {
    public AdminGudang() {
    }

    public AdminGudang(long id, String username, String passwordHash, String nama, boolean aktif) {
        super(id, username, passwordHash, nama, aktif);
    }

    @Override
    public Role getRole() {
        return Role.ADMIN_GUDANG;
    }

    @Override
    public String dashboardTitle() {
        return "Dashboard Admin Gudang";
    }
}
