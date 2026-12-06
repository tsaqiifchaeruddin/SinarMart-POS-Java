package id.sinarmart.common.model;

public enum StatusSync {
    MENUNGGU("Menunggu kirim"),
    TERKIRIM("Terkirim"),
    GAGAL("Gagal kirim");

    private final String label;

    StatusSync(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
