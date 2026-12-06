package id.sinarmart.core.util;

import id.sinarmart.common.dto.DetailPayload;
import id.sinarmart.common.dto.PembayaranPayload;
import id.sinarmart.common.dto.ReturDetailPayload;
import id.sinarmart.common.dto.ReturPayload;
import id.sinarmart.common.dto.TransaksiPayload;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.DetailRetur;
import id.sinarmart.core.model.DetailTransaksi;
import id.sinarmart.core.model.Pembayaran;
import id.sinarmart.core.model.Retur;
import id.sinarmart.core.model.Transaksi;

public final class PayloadMapper {
    private PayloadMapper() {
    }

    public static TransaksiPayload transaksi(Transaksi t) {
        TransaksiPayload p = new TransaksiPayload();
        p.idempotencyKey = t.getIdempotencyKey();
        p.nomor = t.getNomor();
        p.waktu = TimeUtil.millis(t.getWaktu());
        p.kasirNama = t.getKasirNama();
        p.shiftId = t.getShiftId();
        p.subtotal = t.getSubtotal();
        p.diskonOtomatis = t.getDiskonOtomatis();
        p.diskonManual = t.getDiskonManual();
        p.pajakPersen = t.getPajakPersen();
        p.pajakNominal = t.getPajakNominal();
        p.total = t.getTotal();
        p.statusBayar = t.getStatusBayar().name();
        for (DetailTransaksi d : t.getDetails()) {
            p.details.add(new DetailPayload(d.getKodeBarang(), d.getNamaBarang(), d.getQty(),
                    d.getHargaJual(), d.getHargaBeli(), d.getSubtotal()));
        }
        Pembayaran pay = t.getPembayaran();
        if (pay != null) {
            PembayaranPayload pp = new PembayaranPayload();
            pp.metode = pay.getMetode().name();
            pp.nominal = pay.getNominal();
            pp.uangDiterima = pay.getUangDiterima();
            pp.kembalian = pay.getKembalian();
            pp.referensi = pay.getReferensi();
            pp.status = pay.getStatus().name();
            pp.waktu = pay.getWaktu() == null ? 0 : TimeUtil.millis(pay.getWaktu());
            p.pembayaran = pp;
        }
        return p;
    }

    public static ReturPayload retur(Retur r) {
        ReturPayload p = new ReturPayload();
        p.idempotencyKey = r.getIdempotencyKey();
        p.nomor = r.getNomor();
        p.trxNomor = r.getTrxNomor();
        p.waktu = TimeUtil.millis(r.getWaktu());
        p.alasan = r.getAlasan();
        p.kasirNama = r.getKasirNama();
        p.disetujuiOleh = r.getDisetujuiOleh();
        p.totalRefund = r.getTotalRefund();
        p.metodeRefund = r.getMetodeRefund().name();
        for (DetailRetur d : r.getDetails()) {
            ReturDetailPayload dp = new ReturDetailPayload();
            dp.kodeBarang = d.getKodeBarang();
            dp.namaBarang = d.getNamaBarang();
            dp.qty = d.getQty();
            dp.kondisi = d.getKondisi().name();
            dp.hargaSatuan = d.getHargaJual();
            dp.refund = d.getRefund();
            p.details.add(dp);
        }
        return p;
    }
}
