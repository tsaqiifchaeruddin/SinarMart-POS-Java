package id.sinarmart.core.service;

import id.sinarmart.common.error.AccessDeniedException;
import id.sinarmart.common.error.AuthException;
import id.sinarmart.common.error.ValidationException;
import id.sinarmart.common.model.Role;
import id.sinarmart.core.db.Database;
import id.sinarmart.core.model.Pengguna;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.repo.AuditRepository;
import id.sinarmart.core.repo.UserRepository;
import id.sinarmart.core.util.PasswordHasher;

import java.util.List;

public class AuthService {
    private final Database db;
    private final UserRepository userRepo;
    private final AuditRepository auditRepo;

    public AuthService(Database db, UserRepository userRepo, AuditRepository auditRepo) {
        this.db = db;
        this.userRepo = userRepo;
        this.auditRepo = auditRepo;
    }

    public Pengguna login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new AuthException("Username dan password wajib diisi.");
        }
        return db.inTransaction(connection -> {
            Pengguna user = userRepo.findByUsername(connection, username.trim())
                    .orElseThrow(() -> new AuthException("Username atau password salah."));
            if (!user.isAktif()) {
                throw new AuthException("Akun ini sedang dinonaktifkan.");
            }
            if (!PasswordHasher.verify(password, user.getPasswordHash())) {
                auditRepo.log(connection, username, "LOGIN_GAGAL", "Password salah");
                throw new AuthException("Username atau password salah.");
            }
            auditRepo.log(connection, user.getNama(), "LOGIN", "Role " + user.getRole().label());
            return user;
        });
    }

    public Pengguna loginRole(String username, String password, Role expected) {
        Pengguna user = login(username, password);
        if (user.getRole() != expected) {
            throw new AuthException("Akun ini bukan akun " + expected.label() + ".");
        }
        return user;
    }

    public void require(Session session, Role... roles) {
        if (session == null || session.getPengguna() == null) {
            throw new AccessDeniedException("Sesi login tidak ditemukan.");
        }
        for (Role role : roles) {
            if (session.getPengguna().getRole() == role) {
                return;
            }
        }
        throw new AccessDeniedException("Anda tidak memiliki hak akses untuk tindakan ini.");
    }

    public List<Pengguna> listUsers() {
        return db.read(userRepo::findAll);
    }

    public void createUser(Session session, String username, String password, String nama, Role role) {
        require(session, Role.PEMILIK);
        if (username == null || username.isBlank() || password == null || password.length() < 6) {
            throw new ValidationException("Username wajib diisi dan password minimal 6 karakter.");
        }
        db.inTransaction(connection -> {
            if (userRepo.findByUsername(connection, username).isPresent()) {
                throw new ValidationException("Username sudah digunakan.");
            }
            userRepo.insert(connection, username.trim(), PasswordHasher.hash(password), nama, role);
            auditRepo.log(connection, session.getPengguna().getNama(), "TAMBAH_PENGGUNA",
                    username + " / " + role.label());
            return null;
        });
    }

    public void resetPassword(Session session, long userId, String passwordBaru) {
        require(session, Role.PEMILIK);
        if (passwordBaru == null || passwordBaru.length() < 6) {
            throw new ValidationException("Password minimal 6 karakter.");
        }
        db.inTransaction(connection -> {
            userRepo.updatePassword(connection, userId, PasswordHasher.hash(passwordBaru));
            auditRepo.log(connection, session.getPengguna().getNama(), "RESET_PASSWORD", "User id " + userId);
            return null;
        });
    }

    public void setAktif(Session session, long userId, boolean aktif) {
        require(session, Role.PEMILIK);
        db.inTransaction(connection -> {
            if (session.getPengguna().getId() == userId && !aktif) {
                throw new ValidationException("Tidak dapat menonaktifkan akun sendiri.");
            }
            userRepo.setAktif(connection, userId, aktif);
            auditRepo.log(connection, session.getPengguna().getNama(), "UBAH_STATUS_PENGGUNA",
                    "User id " + userId + " -> " + (aktif ? "aktif" : "nonaktif"));
            return null;
        });
    }

    public void ubahNama(Session session, long userId, String nama) {
        require(session, Role.PEMILIK);
        db.inTransaction(connection -> {
            userRepo.updateNama(connection, userId, nama);
            auditRepo.log(connection, session.getPengguna().getNama(), "UBAH_NAMA_PENGGUNA", "User id " + userId);
            return null;
        });
    }

    public boolean verifyOwner(String username, String password) {
        try {
            Pengguna user = db.read(connection -> userRepo.findByUsername(connection, username)
                    .orElseThrow(() -> new AuthException("Akun pemilik tidak ditemukan.")));
            return user.getRole() == Role.PEMILIK && user.isAktif()
                    && PasswordHasher.verify(password, user.getPasswordHash());
        } catch (RuntimeException e) {
            return false;
        }
    }
}
