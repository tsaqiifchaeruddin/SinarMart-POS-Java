package id.sinarmart.core.model;

import id.sinarmart.common.model.Role;

public class Kasir extends Pengguna {
    public Kasir() {
    }

    public Kasir(long id, String username, String passwordHash, String nama, boolean aktif) {
        super(id, username, passwordHash, nama, aktif);
    }

    @Override
    public Role getRole() {
        return Role.KASIR;
    }

    @Override
    public String dashboardTitle() {
        return "Kasir";
    }
}
