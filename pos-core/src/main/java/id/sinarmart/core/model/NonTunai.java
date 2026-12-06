package id.sinarmart.core.model;

import id.sinarmart.common.error.InvalidPaymentException;
import id.sinarmart.common.model.MetodePembayaran;
import id.sinarmart.common.model.StatusPembayaran;

public class NonTunai extends Pembayaran {
    private String bukti;

    public NonTunai(MetodePembayaran metode) {
        super(metode);
        if (!metode.nonTunai()) {
            throw new IllegalArgumentException("NonTunai hanya untuk QRIS/transfer.");
        }
        setStatus(StatusPembayaran.PENDING);
    }

    public NonTunai(MetodePembayaran metode, long nominal, String bukti) {
        this(metode);
        setNominal(nominal);
        this.bukti = bukti;
        setReferensi(bukti);
    }

    @Override
    public void validasi(long total) {
        if (getNominal() != total) {
            throw new InvalidPaymentException(
                    "Pembayaran " + getMetode().label() + " harus tepat " + id.sinarmart.common.util.Money.rupiah(total)
                            + ". Nominal dimasukkan " + id.sinarmart.common.util.Money.rupiah(getNominal()) + ".");
        }
        if (getReferensi() == null || getReferensi().isBlank()) {
            throw new InvalidPaymentException("Nomor referensi/bukti pembayaran wajib diisi.");
        }
        setTotal(total);
        setStatus(StatusPembayaran.LUNAS);
    }

    @Override
    public long getUangDiterima() {
        return getNominal();
    }

    @Override
    public long getKembalian() {
        return 0;
    }

    public String getBukti() { return bukti; }
    public void setBukti(String bukti) { this.bukti = bukti; }
}
