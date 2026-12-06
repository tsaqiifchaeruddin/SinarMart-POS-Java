package id.sinarmart.core.model;

import id.sinarmart.common.model.Role;

public final class PenggunaFactory {
    private PenggunaFactory() {
    }

    public static Pengguna buat(long id, String username, String hash, String nama, Role role, boolean aktif) {
        return switch (role) {
            case PEMILIK -> new Pemilik(id, username, hash, nama, aktif);
            case KASIR -> new Kasir(id, username, hash, nama, aktif);
            case ADMIN_GUDANG -> new AdminGudang(id, username, hash, nama, aktif);
        };
    }
}
