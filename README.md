# Sinar Mart POS 1.1

Aplikasi Point of Sale (POS) desktop untuk **Toko Sinar Mart** menggunakan **Java 21 + Java Swing**.
Proyek dibuat untuk kebutuhan SAS Pemrograman Berbasis Teks dan Grafis (PBTG) dengan arsitektur
**offline-first**: transaksi disimpan lebih dahulu di SQLite lokal, lalu disinkronkan ke server MySQL.

## Fitur Utama

- Login terpisah untuk tiga aktor: **Pemilik**, **Kasir**, dan **Admin Gudang**.
- Password disimpan sebagai hash **PBKDF2** (bukan teks biasa).
- Master barang, kategori, pemasok, stok minimum, dan status peringatan stok per barang.
- Barcode barang unik: satu barcode tidak boleh dipakai oleh lebih dari satu barang; barcode kosong tetap diperbolehkan.
- Khusus Pemilik:
  - mengubah harga beli dan harga jual langsung dari menu Master Barang melalui tombol **Ubah Harga**;
  - melihat riwayat shift semua kasir beserta rincian tunai, non-tunai, refund, ambil/setor kas, uang seharusnya, uang fisik, selisih, dan mutasi kas.
- Transaksi POS:
  - keranjang belanja, pembayaran tunai/QRIS/transfer;
  - diskon otomatis 5% untuk subtotal di atas Rp100.000;
  - diskon manual dengan persetujuan kredensial Pemilik;
  - pajak dapat diatur Pemilik (default 0%);
  - stok baru berkurang saat transaksi **LUNAS**, bukan saat keranjang dibuat;
  - stok dicek ulang saat pembayaran;
  - nomor transaksi harian `TRX-yyyymmdd-nnnn`.
- Aturan harga:
  - **Admin Gudang** wajib mengisi harga jual **lebih besar** dari harga beli;
  - **Pemilik** boleh menetapkan harga jual di bawah harga beli, tetapi wajib memberi alasan dan perubahan dicatat di audit log.
- Shift kasir dan rekonsiliasi kas:
  - buka shift dengan modal awal;
  - catat ambil kas / setor kas;
  - tutup shift dengan uang fisik;
  - rumus: `modal awal + penjualan tunai - refund tunai - ambil kas + setor kas`;
  - QRIS/transfer dilaporkan terpisah dan tidak dihitung sebagai uang laci.
- Retur penjualan:
  - membuat dokumen retur baru; transaksi asli tidak pernah diubah;
  - maksimal 48 jam sejak transaksi;
  - refund proporsional terhadap nominal bersih yang dibayar (setelah diskon);
  - barang baik dapat menambah stok, barang rusak dicatat tanpa menambah stok;
  - refund tunai memerlukan shift kasir yang masih terbuka;
  - persetujuan dilakukan Pemilik.
- Struk:
  - lebar 34 karakter, format uang bertitik, tanggal `dd/MM/yyyy HH:mm`;
  - alamat toko terbagi otomatis ke beberapa baris;
  - file struk disimpan sebagai `.txt`;
  - pencetakan otomatis pertama kali, reprint ditandai `SALINAN #n`.
- Pengadaan:
  - daftar stok menipis;
  - pesanan pembelian ke pemasok;
  - penerimaan barang dengan qty faktur, qty baik, dan qty rusak;
  - barang baik langsung menambah stok;
  - barang rusak tidak menambah stok, tetapi masuk daftar **Retur ke Pemasok**;
  - Admin Gudang menandai barang pengganti sudah diterima, baru stok bertambah;
  - penerimaan yang qty-nya kurang dari faktur menunggu persetujuan Pemilik;
  - pembayaran pemasok tunai atau utang dengan jatuh tempo.
- Sinkronisasi:
  - outbox lokal di SQLite + mirror JSON;
  - idempotency key UUID v4 dengan constraint unik di server;
  - pengiriman ulang aman, server mengembalikan dokumen yang sudah ada;
  - health check server dan mode paksa offline;
  - simulasi kehilangan respons untuk pengujian idempotensi.
- Laporan penjualan, retur, shift, produk terlaris, audit log, dan pengelolaan pengguna.

## Arsitektur

```text
pos-client (Swing)                         pos-server (HttpServer + Swing)
+---------------------------+              +-----------------------------+
| SQLite lokal              |   HTTP/JSON  | MySQL 8 (database utama)    |
| - transaksi, stok, shift  | -----------> | - server_documents          |
| - retur, pengadaan        |  idempotent  | - server_logs               |
| - outbox sinkronisasi     |              | - health check, log         |
+---------------------------+              +-----------------------------+
```

- `pos-common`: DTO, enum, util uang/tanggal, format struk, konfigurasi.
- `pos-core`: model, repository SQLite, service bisnis, seeder, sinkronisasi.
- `pos-client`: aplikasi Swing untuk Pemilik, Kasir, dan Admin Gudang.
- `pos-server`: proses terpisah, HTTP API + database MySQL.

## Prasyarat

- **JDK 21 LTS** (Java 21).
- **Maven 3.9+**.
- **MySQL 8** untuk mode server utama (opsional untuk demo SQLite).
- Windows/Linux/macOS dengan tampilan grafis untuk aplikasi client.

## Build

Dari folder `sinarmart-pos`:

```bash
mvn clean package
```

Di Windows dapat menjalankan `build.bat`. Hasil build:

- `pos-client/target/sinarmart-client.jar`
- `pos-server/target/sinarmart-server.jar`

Menjalankan pengujian saja:

```bash
mvn test
```

Pengujian mencakup 23 skenario bisnis inti (diskon, stok, pembayaran, shift, retur,
retur pemasok, idempotensi nomor transaksi, pajak, harga, barcode unik, riwayat shift,
pengadaan), 3 pengujian API server (idempotensi, kehilangan respons, API key), dan
1 pengujian konstruksi panel client.

## Menjalankan Aplikasi

### 1. Mode demo cepat (tanpa MySQL)

Cocok untuk mencoba aplikasi di komputer lokal:

```bash
# Terminal 1 - server memakai SQLite demo
./run-server-demo.sh        # Windows: run-server-demo.bat

# Terminal 2 - aplikasi client
./run-client.sh             # Windows: run-client.bat
```

Server demo memakai `data/server.db`; client tetap memakai `data/sinarmart.db`.
Data client dan server sengaja dipisahkan.

### 2. Mode utama dengan MySQL 8

1. Jalankan MySQL 8.
2. Buat database dan tabel:

   ```bash
   mysql -u root -p < sql/mysql-schema.sql
   ```

3. Sesuaikan `config/application.properties`:

   ```properties
   db.server.mode=mysql
   db.mysql.user=root
   db.mysql.password=password_anda
   ```

4. Jalankan server:

   ```bash
   ./run-server.sh             # Windows: run-server.bat
   ```

5. Klik **Mulai Server** pada jendela server, lalu jalankan client:

   ```bash
   ./run-client.sh
   ```

> Client boleh dijalankan lebih dahulu dalam kondisi offline. Transaksi akan masuk outbox
> dan dikirim otomatis saat server tersedia.

## Akun Demo

| Aktor | Username | Password |
|---|---|---|
| Pemilik | `pemilik` | `owner123` |
| Kasir | `kasir1` | `kasir123` |
| Admin Gudang | `gudang1` | `gudang123` |

Seeder menyiapkan 5 kategori, 3 pemasok, **14 barang aktif + 1 barang nonaktif**, serta
pengaturan pajak awal **0%**.

## Alur Uji yang Disarankan

1. Login **Kasir**, buka shift dengan modal awal Rp200.000.
2. Buat transaksi:
   - Beras 1 x Rp68.000
   - Minyak 2 x Rp18.000
   - Teh 3 x Rp5.000
   - Subtotal Rp119.000; diskon otomatis 5% = Rp5.950; total Rp113.050.
3. Bayar tunai Rp120.000; kembalian Rp6.950; stok berkurang setelah status LUNAS.
4. Cetak struk; lakukan reprint dari menu **Riwayat & Struk** dan pastikan muncul `SALINAN #1`.
5. Tutup shift dengan uang fisik Rp308.050. Uang seharusnya Rp313.050, sehingga selisih
   `-Rp5.000` (sesuai skenario bukti LKPD).
6. Login **Pemilik**, buka **Persetujuan Retur**, buat retur dari transaksi tadi melalui
   akun kasir, lalu setujui. Stok barang baik bertambah; transaksi asli tetap LUNAS.
7. Login **Admin Gudang**, buka **Pengadaan**, buat pesanan pembelian, lalu terima barang.
   Barang baik langsung masuk stok; barang rusak masuk tab **Retur ke Pemasok** dan tidak
   menambah stok. Jika qty yang diterima kurang dari faktur, penerimaan menunggu persetujuan Pemilik.
8. Masih sebagai Admin Gudang, buka tab **Retur ke Pemasok**, pilih barang cacat, lalu klik
   **Pengganti sudah diterima**. Stok baru bertambah setelah barang pengganti dari pemasok diterima.

## Sinkronisasi dan Idempotensi

- Setiap transaksi/retur mendapat `idempotency_key` UUID v4 sekali saat dibuat.
- Outbox lokal menyimpan status `MENUNGGU`, `TERKIRIM`, atau `GAGAL`.
- Server menyimpan `idempotency_key` dengan constraint `UNIQUE`.
- Jika respons server hilang setelah data tersimpan, client mengirim ulang; server
  mengembalikan dokumen lama dengan `duplicate=true` tanpa membuat data ganda.
- Untuk simulasi, kirim header `X-Simulate-Response-Loss: true` ke endpoint server
  (disediakan untuk pengujian; tidak dipakai client normal).
- Status pembayaran (`PENDING`, `LUNAS`, `VOID`) terpisah dari status sinkronisasi.

## Struktur Proyek

```text
sinarmart-pos/
├── pom.xml
├── config/application.properties
├── sql/mysql-schema.sql
├── pos-common/       # DTO, enum, util, formatter struk
├── pos-core/         # model, SQLite, repository, service, seeder, test
├── pos-client/       # Swing UI: login, owner, kasir, admin gudang
├── pos-server/       # HTTP API, MySQL/SQLite server, UI server
├── build.bat
├── run-client.bat / .sh
├── run-server.bat / .sh
└── run-server-demo.bat / .sh
```

## Konfigurasi Lanjutan

Nilai di `config/application.properties` dapat ditimpa tanpa mengedit file:

```bash
java -Dsinarmart.db.server.mode=sqlite -jar pos-server/target/sinarmart-server.jar
java -Dsinarmart.sync.forceOffline=true -jar pos-client/target/sinarmart-client.jar
```

Atau melalui environment variable, misalnya `SINARMART_DB_SERVER_MODE=sqlite`.

## Catatan Keamanan dan Konsistensi

- Transaksi yang sudah LUNAS bersifat immutable; retur selalu membuat dokumen baru.
- Stok hanya dikurangi saat pembayaran berhasil dan dicek ulang tepat sebelum pengurangan.
- Perubahan harga dan penyesuaian stok dicatat di audit log.
- Diskon manual dan retur tunai membutuhkan otorisasi Pemilik; refund tunai juga
  membutuhkan shift kasir terbuka.
- Database client dan server terpisah; server tidak menyimpan data operasional kasir
  selain dokumen sinkronisasi dan log.

## Troubleshooting

- **`java` tidak ditemukan**: pasang JDK 21 dan pastikan `java -version` menampilkan versi 21.
- **Maven tidak ditemukan**: pasang Maven 3.9+ atau buka proyek lewat NetBeans 21+.
- **Server gagal terhubung ke MySQL**: pastikan service MySQL berjalan, database sudah
  dibuat, dan user/password di `config/application.properties` benar.
- **Ingin mencoba tanpa MySQL**: jalankan `run-server-demo.bat` / `run-server-demo.sh`.
- **Client tidak menemukan server**: aplikasi tetap dapat dipakai offline; cek
  `server.url`, `server.port`, dan `server.apiKey` harus sama di client dan server.
