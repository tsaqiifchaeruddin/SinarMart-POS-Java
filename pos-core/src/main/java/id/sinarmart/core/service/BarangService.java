package id.sinarmart.core.service;

import id.sinarmart.common.error.NotFoundException;
import id.sinarmart.common.error.ValidationException;
import id.sinarmart.common.model.Role;
import id.sinarmart.common.model.StatusBarang;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.Kategori;
import id.sinarmart.core.model.Pemasok;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.repo.AuditRepository;
import id.sinarmart.core.repo.BarangRepository;

import java.util.List;

public class BarangService {
    private final Database db;
    private final BarangRepository repo;
    private final AuditRepository auditRepo;
    private final AuthService auth;

    public BarangService(Database db, BarangRepository repo, AuditRepository auditRepo, AuthService auth) {
        this.db = db;
        this.repo = repo;
        this.auditRepo = auditRepo;
        this.auth = auth;
    }

    public List<Barang> list(boolean hanyaAktif) {
        return db.read(connection -> repo.findAll(connection, hanyaAktif));
    }

    public List<Barang> search(String keyword, boolean hanyaAktif) {
        return db.read(connection -> repo.search(connection, keyword, hanyaAktif));
    }

    public List<Barang> stokMenipis() {
        return db.read(repo::findLowStock);
    }

    public Barang findById(long id) {
        return db.read(connection -> repo.findById(connection, id)
                .orElseThrow(() -> new NotFoundException("Barang tidak ditemukan.")));
    }

    public Barang findByKode(String kode) {
        return db.read(connection -> repo.findByKode(connection, kode)
                .orElseThrow(() -> new NotFoundException("Barang dengan kode " + kode + " tidak ditemukan.")));
    }

    public Barang findByBarcode(String barcode) {
        return db.read(connection -> repo.findByBarcode(connection, barcode)
                .orElseThrow(() -> new NotFoundException("Barcode tidak terdaftar.")));
    }

    public long simpan(Session session, Barang barang, String alasan) {
        auth.require(session, Role.PEMILIK, Role.ADMIN_GUDANG);
        if (barang.getKode() == null || barang.getKode().isBlank()) {
            throw new ValidationException("Kode barang wajib diisi.");
        }
        if (barang.getNama() == null || barang.getNama().isBlank()) {
            throw new ValidationException("Nama barang wajib diisi.");
        }
        if (barang.getStok() < 0 || barang.getStokMinimum() < 0) {
            throw new ValidationException("Stok tidak boleh negatif.");
        }
        String barcode = barang.getBarcode() == null ? null : barang.getBarcode().trim();
        barang.setBarcode(barcode == null || barcode.isEmpty() ? null : barcode);
        barang.validasiHarga(session.getPengguna().getRole());
        boolean ownerBelowCost = session.getPengguna().getRole() == Role.PEMILIK
                && barang.getHargaJual() < barang.getHargaBeli();
        if (ownerBelowCost && (alasan == null || alasan.isBlank())) {
            throw new ValidationException("Harga jual di bawah harga beli wajib disertai alasan Pemilik.");
        }
        return db.inTransaction(connection -> {
            if (barang.getBarcode() != null
                    && repo.existsBarcode(connection, barang.getBarcode(), barang.getId())) {
                throw new ValidationException("Barcode " + barang.getBarcode()
                        + " sudah dipakai oleh barang lain. Setiap barcode harus unik.");
            }
            long id;
            if (barang.getId() == 0) {
                id = repo.insert(connection, barang);
                barang.setId(id);
                auditRepo.log(connection, session.getPengguna().getNama(), "TAMBAH_BARANG",
                        barang.getKode() + " - " + barang.getNama());
            } else {
                Barang lama = repo.findById(connection, barang.getId())
                        .orElseThrow(() -> new NotFoundException("Barang tidak ditemukan."));
                if (barang.getHargaBeli() != lama.getHargaBeli() || barang.getHargaJual() != lama.getHargaJual()) {
                    repo.logHarga(connection, barang.getId(), lama.getHargaBeli(), barang.getHargaBeli(),
                            lama.getHargaJual(), barang.getHargaJual(), session.getPengguna().getNama(), alasan);
                }
                repo.update(connection, barang);
                id = barang.getId();
                auditRepo.log(connection, session.getPengguna().getNama(), "UBAH_BARANG",
                        barang.getKode() + " - " + barang.getNama());
            }
            return id;
        });
    }

    public void setAktif(Session session, long barangId, boolean aktif) {
        auth.require(session, Role.PEMILIK, Role.ADMIN_GUDANG);
        db.inTransaction(connection -> {
            Barang barang = repo.findById(connection, barangId)
                    .orElseThrow(() -> new NotFoundException("Barang tidak ditemukan."));
            barang.setAktif(aktif);
            repo.update(connection, barang);
            auditRepo.log(connection, session.getPengguna().getNama(),
                    aktif ? "AKTIFKAN_BARANG" : "NONAKTIFKAN_BARANG", barang.getKode());
            return null;
        });
    }

    public void sesuaikanStok(Session session, long barangId, int stokBaru, String alasan) {
        auth.require(session, Role.PEMILIK, Role.ADMIN_GUDANG);
        if (stokBaru < 0) {
            throw new ValidationException("Stok tidak boleh negatif.");
        }
        if (alasan == null || alasan.isBlank()) {
            throw new ValidationException("Alasan penyesuaian stok wajib diisi.");
        }
        db.inTransaction(connection -> {
            Barang barang = repo.findById(connection, barangId)
                    .orElseThrow(() -> new NotFoundException("Barang tidak ditemukan."));
            repo.updateStok(connection, barangId, stokBaru);
            repo.logPenyesuaian(connection, barangId, barang.getStok(), stokBaru, alasan,
                    session.getPengguna().getNama());
            auditRepo.log(connection, session.getPengguna().getNama(), "PENYESUAIAN_STOK",
                    barang.getKode() + ": " + barang.getStok() + " -> " + stokBaru + " (" + alasan + ")");
            return null;
        });
    }

    public List<Kategori> kategori() {
        return db.read(repo::findKategori);
    }

    public long tambahKategori(Session session, String nama) {
        auth.require(session, Role.PEMILIK, Role.ADMIN_GUDANG);
        if (nama == null || nama.isBlank()) {
            throw new ValidationException("Nama kategori wajib diisi.");
        }
        return db.inTransaction(connection -> repo.insertKategori(connection, nama.trim()));
    }

    public List<Pemasok> pemasok() {
        return db.read(repo::findPemasok);
    }

    public long tambahPemasok(Session session, Pemasok pemasok) {
        auth.require(session, Role.PEMILIK, Role.ADMIN_GUDANG);
        if (pemasok.getKode() == null || pemasok.getKode().isBlank()
                || pemasok.getNama() == null || pemasok.getNama().isBlank()) {
            throw new ValidationException("Kode dan nama pemasok wajib diisi.");
        }
        return db.inTransaction(connection -> repo.insertPemasok(connection, pemasok));
    }

    public long jumlahAktif() {
        return list(true).size();
    }

    public StatusBarang status(Barang barang) {
        return barang.statusStok();
    }
}
