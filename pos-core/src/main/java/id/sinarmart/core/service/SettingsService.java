package id.sinarmart.core.service;

import id.sinarmart.common.error.ValidationException;
import id.sinarmart.common.model.Role;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.repo.AuditRepository;
import id.sinarmart.core.repo.SettingsRepository;

import java.util.Map;

public class SettingsService {
    private final Database db;
    private final SettingsRepository repo;
    private final AuditRepository auditRepo;

    public SettingsService(Database db, SettingsRepository repo, AuditRepository auditRepo) {
        this.db = db;
        this.repo = repo;
        this.auditRepo = auditRepo;
    }

    public Map<String, String> semua() {
        return db.read(repo::getAll);
    }

    public String get(String kunci, String fallback) {
        return db.read(connection -> repo.get(connection, kunci, fallback));
    }

    public double pajakPersen() {
        return db.read(connection -> repo.getDouble(connection, "pajak.persen", 0));
    }

    public void simpanPengaturan(Session session, Map<String, String> values) {
        if (session == null || session.getPengguna().getRole() != Role.PEMILIK) {
            throw new ValidationException("Hanya Pemilik yang dapat mengubah pengaturan.");
        }
        if (values.containsKey("pajak.persen")) {
            double p = parsePajak(values.get("pajak.persen"));
            values.put("pajak.persen", String.valueOf(p));
        }
        db.inTransaction(connection -> {
            for (Map.Entry<String, String> entry : values.entrySet()) {
                repo.set(connection, entry.getKey(), entry.getValue() == null ? "" : entry.getValue());
            }
            auditRepo.log(connection, session.getPengguna().getNama(), "UBAH_PENGATURAN",
                    String.join(", ", values.keySet()));
            return null;
        });
    }

    public void simpanPajak(Session session, double persen) {
        if (session == null || session.getPengguna().getRole() != Role.PEMILIK) {
            throw new ValidationException("Hanya Pemilik yang dapat mengubah pajak.");
        }
        double value = parsePajak(String.valueOf(persen));
        db.inTransaction(connection -> {
            repo.set(connection, "pajak.persen", String.valueOf(value));
            auditRepo.log(connection, session.getPengguna().getNama(), "UBAH_PAJAK", value + "%");
            return null;
        });
    }

    private double parsePajak(String value) {
        try {
            double p = Double.parseDouble(value.trim().replace(',', '.'));
            if (p < 0 || p > 100) {
                throw new ValidationException("Pajak harus di antara 0% dan 100%.");
            }
            return p;
        } catch (NumberFormatException e) {
            throw new ValidationException("Nilai pajak tidak valid.");
        }
    }

    public String namaToko() {
        return get("toko.nama", "TOKO SINAR MART");
    }

    public String footer() {
        return get("struk.footer", "Terima kasih, selamat belanja");
    }
}
