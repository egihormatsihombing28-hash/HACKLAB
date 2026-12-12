package hacklab.core;

import java.util.Map;

/** Login, registrasi pemain, dan pembuatan hash untuk akun awal. */
public final class AuthService {
    private static final DatabaseManager db = DatabaseManager.get();
    private AuthService() {}

    /** Akun seed memiliki hash 'PENDING'; hash asli dibuat di sini saat aplikasi pertama kali jalan. */
    public static void ensureDefaultAccounts() {
        for (Map<String, Object> r : db.rows("SELECT id, username FROM users WHERE password_hash='PENDING'")) {
            String u = (String) r.get("username");
            String pw = u.equals("admin") ? "admin123" : "player123";
            db.execute("UPDATE users SET password_hash=? WHERE id=?", PasswordUtil.hash(pw), r.get("id"));
        }
    }

    public static User login(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty())
            throw new IllegalArgumentException("Username dan password wajib diisi.");
        Map<String, Object> r = db.row("SELECT * FROM users WHERE username=?", username.trim());
        if (r == null || !PasswordUtil.verify(password, (String) r.get("password_hash")))
            throw new IllegalArgumentException("Username atau password salah.");
        if (!"Active".equals(r.get("status"))) throw new IllegalArgumentException("Akun ditangguhkan. Hubungi admin.");
        User u = build(r);
        Session.set(u);
        ProgressManager.log(u.getId(), "LOGIN", u.getUsername() + " masuk sebagai " + u.getRoleLabel());
        return u;
    }

    public static void register(String fullName, String email, String username, String password) {
        if (fullName.trim().isEmpty() || username.trim().length() < 3) throw new IllegalArgumentException("Nama wajib diisi dan username minimal 3 karakter.");
        if (password.length() < 8) throw new IllegalArgumentException("Password minimal 8 karakter.");
        if (db.count("SELECT COUNT(*) FROM users WHERE username=?", username.trim()) > 0) throw new IllegalArgumentException("Username sudah dipakai.");
        long id = db.insert("INSERT INTO users (username,password_hash,full_name,email,role) VALUES (?,?,?,?, 'PLAYER')",
                username.trim(), PasswordUtil.hash(password), fullName.trim(), email.trim());
        ProgressManager.log((int) id, "REGISTER", "Pemain baru: " + username.trim());
    }

    private static User build(Map<String, Object> r) {
        int id = ((Number) r.get("id")).intValue();
        String u = (String) r.get("username"), n = (String) r.get("full_name"), e = (String) r.get("email");
        return "ADMIN".equals(r.get("role")) ? new Admin(id, u, n, e) : new Player(id, u, n, e);
    }
}
