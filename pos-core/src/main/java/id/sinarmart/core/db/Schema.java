package id.sinarmart.core.db;

public final class Schema {
    private Schema() {
    }

    public static final String SQL = """
            CREATE TABLE IF NOT EXISTS pengguna (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL UNIQUE,
                password_hash TEXT NOT NULL,
                nama TEXT NOT NULL,
                role TEXT NOT NULL,
                aktif INTEGER NOT NULL DEFAULT 1,
                created_at TEXT NOT NULL
            );

            CREATE TABLE IF NOT EXISTS kategori (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nama TEXT NOT NULL UNIQUE
            );

            CREATE TABLE IF NOT EXISTS pemasok (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                kode TEXT NOT NULL UNIQUE,
                nama TEXT NOT NULL,
                kontak TEXT,
                alamat TEXT,
                aktif INTEGER NOT NULL DEFAULT 1
            );

            CREATE TABLE IF NOT EXISTS barang (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                kode TEXT NOT NULL UNIQUE,
                barcode TEXT,
                nama TEXT NOT NULL,
                kategori_id INTEGER,
                satuan TEXT,
                harga_beli INTEGER NOT NULL DEFAULT 0,
                harga_jual INTEGER NOT NULL DEFAULT 0,
                stok INTEGER NOT NULL DEFAULT 0,
                stok_minimum INTEGER NOT NULL DEFAULT 0,
                aktif INTEGER NOT NULL DEFAULT 1,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL,
                FOREIGN KEY (kategori_id) REFERENCES kategori(id)
            );
            CREATE INDEX IF NOT EXISTS idx_barang_nama ON barang(nama);
            CREATE INDEX IF NOT EXISTS idx_barang_barcode ON barang(barcode);

            CREATE TABLE IF NOT EXISTS harga_log (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                barang_id INTEGER NOT NULL,
                harga_beli_lama INTEGER NOT NULL,
                harga_beli_baru INTEGER NOT NULL,
                harga_jual_lama INTEGER NOT NULL,
                harga_jual_baru INTEGER NOT NULL,
                diubah_oleh TEXT NOT NULL,
                alasan TEXT,
                waktu TEXT NOT NULL,
                FOREIGN KEY (barang_id) REFERENCES barang(id)
            );

            CREATE TABLE IF NOT EXISTS penyesuaian_stok (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                barang_id INTEGER NOT NULL,
                stok_lama INTEGER NOT NULL,
                stok_baru INTEGER NOT NULL,
                alasan TEXT NOT NULL,
                oleh TEXT NOT NULL,
                waktu TEXT NOT NULL,
                FOREIGN KEY (barang_id) REFERENCES barang(id)
            );

            CREATE TABLE IF NOT EXISTS shift (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                kasir_id INTEGER NOT NULL,
                waktu_buka TEXT NOT NULL,
                waktu_tutup TEXT,
                modal_awal INTEGER NOT NULL,
                total_tunai INTEGER NOT NULL DEFAULT 0,
                total_nontunai INTEGER NOT NULL DEFAULT 0,
                total_refund_tunai INTEGER NOT NULL DEFAULT 0,
                total_ambil_kas INTEGER NOT NULL DEFAULT 0,
                total_setor_kas INTEGER NOT NULL DEFAULT 0,
                jumlah_transaksi INTEGER NOT NULL DEFAULT 0,
                uang_fisik INTEGER NOT NULL DEFAULT 0,
                selisih INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL,
                catatan TEXT,
                FOREIGN KEY (kasir_id) REFERENCES pengguna(id)
            );
            CREATE UNIQUE INDEX IF NOT EXISTS ux_shift_open ON shift(kasir_id) WHERE status = 'BUKA';

            CREATE TABLE IF NOT EXISTS transaksi (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nomor TEXT NOT NULL UNIQUE,
                shift_id INTEGER NOT NULL,
                kasir_id INTEGER NOT NULL,
                waktu TEXT NOT NULL,
                subtotal INTEGER NOT NULL,
                diskon_otomatis INTEGER NOT NULL DEFAULT 0,
                diskon_manual INTEGER NOT NULL DEFAULT 0,
                diskon_manual_oleh TEXT,
                diskon_manual_alasan TEXT,
                pajak_persen REAL NOT NULL DEFAULT 0,
                pajak_nominal INTEGER NOT NULL DEFAULT 0,
                total INTEGER NOT NULL,
                status_bayar TEXT NOT NULL,
                sync_status TEXT NOT NULL,
                idempotency_key TEXT NOT NULL UNIQUE,
                created_at TEXT NOT NULL,
                FOREIGN KEY (shift_id) REFERENCES shift(id),
                FOREIGN KEY (kasir_id) REFERENCES pengguna(id)
            );
            CREATE INDEX IF NOT EXISTS idx_transaksi_waktu ON transaksi(waktu);
            CREATE INDEX IF NOT EXISTS idx_transaksi_shift ON transaksi(shift_id);
            CREATE INDEX IF NOT EXISTS idx_transaksi_sync ON transaksi(sync_status);

            CREATE TABLE IF NOT EXISTS detail_transaksi (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                transaksi_id INTEGER NOT NULL,
                barang_id INTEGER NOT NULL,
                kode_barang TEXT NOT NULL,
                nama_barang TEXT NOT NULL,
                qty INTEGER NOT NULL,
                harga_jual INTEGER NOT NULL,
                harga_beli INTEGER NOT NULL,
                subtotal INTEGER NOT NULL,
                FOREIGN KEY (transaksi_id) REFERENCES transaksi(id) ON DELETE CASCADE,
                FOREIGN KEY (barang_id) REFERENCES barang(id),
                UNIQUE (transaksi_id, barang_id)
            );

            CREATE TABLE IF NOT EXISTS pembayaran (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                transaksi_id INTEGER NOT NULL UNIQUE,
                metode TEXT NOT NULL,
                nominal INTEGER NOT NULL,
                total INTEGER NOT NULL,
                uang_diterima INTEGER NOT NULL,
                kembalian INTEGER NOT NULL,
                referensi TEXT,
                status TEXT NOT NULL,
                waktu TEXT NOT NULL,
                FOREIGN KEY (transaksi_id) REFERENCES transaksi(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS retur (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nomor TEXT NOT NULL UNIQUE,
                transaksi_id INTEGER NOT NULL,
                trx_nomor TEXT NOT NULL,
                kasir_id INTEGER NOT NULL,
                kasir_nama TEXT NOT NULL,
                shift_id INTEGER,
                disetujui_oleh TEXT,
                waktu TEXT NOT NULL,
                alasan TEXT NOT NULL,
                total_refund INTEGER NOT NULL DEFAULT 0,
                metode_refund TEXT NOT NULL,
                status TEXT NOT NULL,
                sync_status TEXT NOT NULL,
                idempotency_key TEXT NOT NULL UNIQUE,
                FOREIGN KEY (transaksi_id) REFERENCES transaksi(id),
                FOREIGN KEY (kasir_id) REFERENCES pengguna(id)
            );
            CREATE INDEX IF NOT EXISTS idx_retur_trx ON retur(transaksi_id);

            CREATE TABLE IF NOT EXISTS detail_retur (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                retur_id INTEGER NOT NULL,
                barang_id INTEGER NOT NULL,
                kode_barang TEXT NOT NULL,
                nama_barang TEXT NOT NULL,
                qty INTEGER NOT NULL,
                kondisi TEXT NOT NULL,
                harga_jual INTEGER NOT NULL,
                harga_beli INTEGER NOT NULL,
                refund INTEGER NOT NULL,
                FOREIGN KEY (retur_id) REFERENCES retur(id) ON DELETE CASCADE,
                FOREIGN KEY (barang_id) REFERENCES barang(id)
            );

            CREATE TABLE IF NOT EXISTS mutasi_kas (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shift_id INTEGER NOT NULL,
                tipe TEXT NOT NULL,
                jumlah INTEGER NOT NULL,
                alasan TEXT NOT NULL,
                disetujui_oleh TEXT NOT NULL,
                waktu TEXT NOT NULL,
                FOREIGN KEY (shift_id) REFERENCES shift(id)
            );

            CREATE TABLE IF NOT EXISTS outbox (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                jenis TEXT NOT NULL,
                ref_id INTEGER NOT NULL,
                idempotency_key TEXT NOT NULL UNIQUE,
                payload TEXT NOT NULL,
                status TEXT NOT NULL,
                attempts INTEGER NOT NULL DEFAULT 0,
                last_error TEXT,
                next_attempt TEXT,
                created_at TEXT NOT NULL,
                sent_at TEXT
            );
            CREATE INDEX IF NOT EXISTS idx_outbox_status ON outbox(status);

            CREATE TABLE IF NOT EXISTS pengaturan (
                kunci TEXT PRIMARY KEY,
                nilai TEXT NOT NULL
            );

            CREATE TABLE IF NOT EXISTS audit_log (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                aktor TEXT NOT NULL,
                aksi TEXT NOT NULL,
                detail TEXT,
                waktu TEXT NOT NULL
            );
            CREATE INDEX IF NOT EXISTS idx_audit_waktu ON audit_log(waktu);

            CREATE TABLE IF NOT EXISTS harian_counter (
                tanggal TEXT PRIMARY KEY,
                last_seq INTEGER NOT NULL
            );

            CREATE TABLE IF NOT EXISTS pesanan_pembelian (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nomor TEXT NOT NULL UNIQUE,
                pemasok_id INTEGER NOT NULL,
                tanggal TEXT NOT NULL,
                status TEXT NOT NULL,
                total INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY (pemasok_id) REFERENCES pemasok(id)
            );

            CREATE TABLE IF NOT EXISTS detail_pesanan (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pesanan_id INTEGER NOT NULL,
                barang_id INTEGER NOT NULL,
                kode_barang TEXT NOT NULL,
                nama_barang TEXT NOT NULL,
                qty INTEGER NOT NULL,
                harga_beli INTEGER NOT NULL,
                subtotal INTEGER NOT NULL,
                FOREIGN KEY (pesanan_id) REFERENCES pesanan_pembelian(id) ON DELETE CASCADE,
                FOREIGN KEY (barang_id) REFERENCES barang(id)
            );

            CREATE TABLE IF NOT EXISTS penerimaan_barang (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nomor TEXT NOT NULL UNIQUE,
                pesanan_id INTEGER,
                pemasok_id INTEGER NOT NULL,
                faktur TEXT NOT NULL,
                tanggal TEXT NOT NULL,
                status TEXT NOT NULL,
                disetujui_oleh TEXT,
                waktu_approve TEXT,
                catatan TEXT,
                FOREIGN KEY (pesanan_id) REFERENCES pesanan_pembelian(id),
                FOREIGN KEY (pemasok_id) REFERENCES pemasok(id)
            );

            CREATE TABLE IF NOT EXISTS detail_penerimaan (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                penerimaan_id INTEGER NOT NULL,
                barang_id INTEGER NOT NULL,
                kode_barang TEXT NOT NULL,
                nama_barang TEXT NOT NULL,
                qty_faktur INTEGER NOT NULL,
                qty_baik INTEGER NOT NULL,
                qty_rusak INTEGER NOT NULL,
                qty_diganti INTEGER NOT NULL DEFAULT 0,
                harga_beli INTEGER NOT NULL,
                FOREIGN KEY (penerimaan_id) REFERENCES penerimaan_barang(id) ON DELETE CASCADE,
                FOREIGN KEY (barang_id) REFERENCES barang(id)
            );

            CREATE TABLE IF NOT EXISTS retur_pemasok (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nomor TEXT NOT NULL UNIQUE,
                penerimaan_id INTEGER NOT NULL,
                detail_penerimaan_id INTEGER NOT NULL,
                pemasok_id INTEGER NOT NULL,
                barang_id INTEGER NOT NULL,
                kode_barang TEXT NOT NULL,
                nama_barang TEXT NOT NULL,
                qty INTEGER NOT NULL,
                harga_beli INTEGER NOT NULL,
                status TEXT NOT NULL,
                alasan TEXT,
                waktu TEXT NOT NULL,
                diterima_oleh TEXT,
                waktu_diterima TEXT,
                catatan TEXT,
                FOREIGN KEY (penerimaan_id) REFERENCES penerimaan_barang(id) ON DELETE CASCADE,
                FOREIGN KEY (detail_penerimaan_id) REFERENCES detail_penerimaan(id) ON DELETE CASCADE,
                FOREIGN KEY (pemasok_id) REFERENCES pemasok(id),
                FOREIGN KEY (barang_id) REFERENCES barang(id)
            );

            CREATE INDEX IF NOT EXISTS idx_retur_pemasok_status ON retur_pemasok(status);
            CREATE INDEX IF NOT EXISTS idx_retur_pemasok_penerimaan ON retur_pemasok(penerimaan_id);

            CREATE TABLE IF NOT EXISTS pembayaran_pemasok (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                penerimaan_id INTEGER NOT NULL,
                tipe TEXT NOT NULL,
                jumlah INTEGER NOT NULL,
                jatuh_tempo TEXT,
                status TEXT NOT NULL,
                waktu TEXT NOT NULL,
                FOREIGN KEY (penerimaan_id) REFERENCES penerimaan_barang(id)
            );
            """;
}
