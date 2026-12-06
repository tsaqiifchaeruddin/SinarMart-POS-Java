package id.sinarmart.core.model;

import id.sinarmart.common.error.InvalidPaymentException;
import id.sinarmart.common.model.MetodePembayaran;
import id.sinarmart.common.model.StatusPembayaran;

public class Tunai extends Pembayaran {
    private long uangDiterima;

    public Tunai() {
        super(MetodePembayaran.TUNAI);
    }

    public Tunai(long uangDiterima) {
        super(MetodePembayaran.TUNAI);
        this.uangDiterima = uangDiterima;
    }

    @Override
    public void validasi(long total) {
        if (uangDiterima < total) {
            throw new InvalidPaymentException(
                    "Pembayaran tunai kurang " + id.sinarmart.common.util.Money.format(total - uangDiterima)
                            + " dari total " + id.sinarmart.common.util.Money.rupiah(total) + ".");
        }
        setNominal(uangDiterima);
        setTotal(total);
        setStatus(StatusPembayaran.LUNAS);
    }

    @Override
    public long getUangDiterima() { return uangDiterima; }
    public void setUangDiterima(long uangDiterima) { this.uangDiterima = uangDiterima; }

    @Override
    public long getKembalian() {
        return Math.max(0, uangDiterima - getTotal());
    }

    public long kembalian(long total) {
        return Math.max(0, uangDiterima - total);
    }
}
