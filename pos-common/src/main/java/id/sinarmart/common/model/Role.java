package id.sinarmart.common.model;

public enum Role {
    PEMILIK("Pemilik"),
    KASIR("Kasir"),
    ADMIN_GUDANG("Admin Gudang");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
