# HACKLAB - Cybersecurity Learning & Simulation Platform
Java Swing + Java OOP + MySQL (XAMPP) + JDBC.

## Cara menjalankan
1. Nyalakan **MySQL** di XAMPP.
2. Import `database/hacklab_db.sql` (phpMyAdmin > Import, atau `mysql -u root < database/hacklab_db.sql`).
3. Download **mysql-connector-j** dan taruh `.jar` di folder `lib/`.
4. Build lalu run: `build.bat` -> `run.bat` (Windows) atau `./build.sh` -> `./run.sh`.
   (Atau buka folder ini di NetBeans/IntelliJ, tambahkan jar sebagai library, jalankan `hacklab.ui.Main`.)
5. Login awal: **admin / admin123** (Admin Panel) dan **player / player123** (Player). Hash password dibuat otomatis saat pertama kali aplikasi berjalan.

Jika MySQL punya password / host berbeda, set environment variable: `HACKLAB_DB_USER`, `HACKLAB_DB_PASS`, `HACKLAB_DB_HOST`, `HACKLAB_DB_PORT`.

## Struktur
```
database/hacklab_db.sql      16 tabel + data awal (11 path, 16 modul, 18 lesson, 6 lab, 5 misi, 5 target, 8 tools, 8 badge)
src/hacklab/core/            model + logika (User, Admin, Player, DatabaseManager, AuthService, ProgressManager, ReportManager, PasswordUtil, Session)
src/hacklab/tools/           Tool (abstract) + 8 tools simulasi + ToolFactory
src/hacklab/ui/              Theme, LoginFrame, AdminFrame, CrudPanel, PlayerFrame + panel pemain, Main
```

## Penerapan konsep PBO
| Konsep | Di mana |
|---|---|
| Inheritance | `Admin` dan `Player` mewarisi `User` |
| Encapsulation | atribut `User` private + getter; `DatabaseManager` menyembunyikan JDBC |
| Abstraction | `User` (abstract), `Tool` (abstract class) |
| Polymorphism | `Tool.createPanel()` diimplementasi berbeda oleh 8 tool; `User.getRoleLabel()` |
| Exception handling | `DatabaseException`, validasi input, pesan error ramah di UI |
| Singleton / Factory | `DatabaseManager`, `ToolFactory` (membuat tool dari kolom `tool_class`) |

## Hubungan data
`learning_paths -> modules -> lessons`, `modules -> labs -> lab_steps`, `labs -> missions (prasyarat)`, `missions -> mission_steps -> lab_targets & tools`,
`users -> user_progress / lab_attempts / user_badges`, `badges -> user_badges`, `users -> announcements / activity_logs`.

## Tahap pengerjaan (sesuai rancangan)
| Tahap | Isi | Status di proyek ini |
|---|---|---|
| 1 Admin Foundation | login, dashboard, sidebar 12 menu | Selesai (`LoginFrame`, `AdminFrame`) |
| 2 Database | hacklab_db + 16 tabel + relasi | Selesai (`hacklab_db.sql`) |
| 3 Learning Management | CRUD Path, Modul, Lesson + 11 path awal | Selesai (`CrudPanel`; materi mendalam PATH 00-02) |
| 4 Lab & Mission | CRUD lab, langkah, misi, target, tools | Selesai (tab Labs/Lab Steps, Missions/Mission Steps) |
| 5 Player Application | dashboard, materi, lab, misi, profil | Selesai (`PlayerFrame` + panel) |
| 6 Simulation Engine | Network Map, Port Inspector, Password Auditor, SQL Lab, dll. | Selesai (8 tools) |
| 7 Progress System | XP tanpa batas, skill progress, badge, buka misi | Selesai (`ProgressManager`) |
| 8 Testing & Finalization | uji fitur, hak akses, validasi, demo | Lihat checklist di bawah |

## Checklist uji sebelum demo
- Login admin dan player; login salah -> pesan error; akun `Suspended` ditolak.
- Admin: tambah / ubah / hapus di tiap menu; hapus data yang masih dipakai -> muncul pesan relasi.
- Admin: tambah lesson baru -> muncul di Learning Paths milik player.
- Player: selesaikan lesson (+10 XP, hanya sekali), lab, misi; ulangi lab (XP tidak dobel); misi terkunci sampai lab prasyarat selesai.
- Badge terbuka otomatis; Profile > Ekspor laporan; Admin > Reports.
- Tutup MySQL lalu login -> pesan "Database tidak dapat diakses".

## Catatan keamanan
- Semua query memakai `PreparedStatement`.
- Password disimpan sebagai **PBKDF2-HMAC-SHA256 + salt acak** (bawaan JDK). Jika ingin BCrypt/Argon2, ganti isi `PasswordUtil` (API tetap `hash` / `verify`).
- Semua tool hanya simulasi di dalam aplikasi; IP `192.0.2.x` adalah blok dokumentasi, bukan server sungguhan.
