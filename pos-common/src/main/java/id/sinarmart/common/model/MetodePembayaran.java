package id.sinarmart.common.model;

public enum MetodePembayaran {
    TUNAI("Tunai"),
    QRIS("QRIS"),
    TRANSFER("Transfer Bank");

    private final String label;

    MetodePembayaran(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean nonTunai() {
        return this != TUNAI;
    }
}
