package id.sinarmart.core.model;

import id.sinarmart.common.model.Role;

public class Pemilik extends Pengguna {
    public Pemilik() {
    }

    public Pemilik(long id, String username, String passwordHash, String nama, boolean aktif) {
        super(id, username, passwordHash, nama, aktif);
    }

    @Override
    public Role getRole() {
        return Role.PEMILIK;
    }

    @Override
    public String dashboardTitle() {
        return "Dashboard Pemilik";
    }
}
