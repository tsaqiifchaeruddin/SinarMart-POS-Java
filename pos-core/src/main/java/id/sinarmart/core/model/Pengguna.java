package id.sinarmart.core.model;

import id.sinarmart.common.model.Role;

public abstract class Pengguna {
    private long id;
    private String username;
    private String passwordHash;
    private String nama;
    private boolean aktif = true;

    protected Pengguna() {
    }

    protected Pengguna(long id, String username, String passwordHash, String nama, boolean aktif) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.nama = nama;
        this.aktif = aktif;
    }

    public abstract Role getRole();

    public abstract String dashboardTitle();

    public String getRoleLabel() {
        return getRole().label();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }

    @Override
    public String toString() {
        return nama + " (" + getRole().label() + ")";
    }
}
