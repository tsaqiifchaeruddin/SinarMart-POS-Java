package id.sinarmart.core.model;

public class Session {
    private final Pengguna pengguna;
    private Shift shiftAktif;

    public Session(Pengguna pengguna) {
        this.pengguna = pengguna;
    }

    public Pengguna getPengguna() { return pengguna; }
    public Shift getShiftAktif() { return shiftAktif; }
    public void setShiftAktif(Shift shiftAktif) { this.shiftAktif = shiftAktif; }
    public boolean hasShift() { return shiftAktif != null && shiftAktif.isBuka(); }
}
