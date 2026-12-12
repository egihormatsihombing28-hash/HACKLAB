package hacklab.core;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

/** Membuat laporan teks perkembangan pemain dan ringkasan sistem. */
public final class ReportManager {
    private static final DatabaseManager db = DatabaseManager.get();
    private ReportManager() {}

    public static String playerReport(int userId) {
        Map<String, Object> u = db.row("SELECT * FROM users WHERE id=?", userId);
        int xp = ProgressManager.getXp(userId);
        StringBuilder sb = new StringBuilder();
        sb.append("HACKLAB - PLAYER PROGRESS REPORT\n").append("=".repeat(40)).append("\n");
        sb.append("Nama      : ").append(u.get("full_name")).append("\nUsername  : ").append(u.get("username"));
        sb.append("\nRank      : ").append(ProgressManager.rankFor(xp)).append("\nTotal XP  : ").append(xp);
        sb.append("\nLesson    : ").append(ProgressManager.countDone(userId, "LESSON")).append(" selesai");
        sb.append("\nLab       : ").append(ProgressManager.countDone(userId, "LAB")).append(" selesai");
        sb.append("\nMisi      : ").append(ProgressManager.countDone(userId, "MISSION")).append(" selesai");
        sb.append("\nDibuat    : ").append(LocalDateTime.now()).append("\n\nSKILL PROGRESS\n");
        for (Map.Entry<String, Integer> e : ProgressManager.skillProgress(userId).entrySet())
            sb.append(String.format("  %-20s %3d%%%n", e.getKey(), e.getValue()));
        sb.append("\nBADGES\n");
        List<Map<String, Object>> bs = db.rows("SELECT b.name, ub.earned_at FROM user_badges ub JOIN badges b ON b.id=ub.badge_id WHERE ub.user_id=?", userId);
        if (bs.isEmpty()) sb.append("  (belum ada)\n");
        for (Map<String, Object> b : bs) sb.append("  - ").append(b.get("name")).append(" (").append(b.get("earned_at")).append(")\n");
        sb.append("\nRIWAYAT PERCOBAAN TERAKHIR\n");
        for (Map<String, Object> a : db.rows("SELECT COALESCE(l.code,m.code) code, a.success, a.xp_earned, a.attempted_at FROM lab_attempts a LEFT JOIN labs l ON l.id=a.lab_id LEFT JOIN missions m ON m.id=a.mission_id WHERE a.user_id=? ORDER BY a.id DESC LIMIT 20", userId))
            sb.append(String.format("  %-10s %-8s +%s XP  %s%n", a.get("code"), ((Number) a.get("success")).intValue() == 1 ? "BERHASIL" : "GAGAL", a.get("xp_earned"), a.get("attempted_at")));
        return sb.toString();
    }

    public static String systemReport() {
        StringBuilder sb = new StringBuilder("HACKLAB - SYSTEM SUMMARY\n").append("=".repeat(40)).append("\n");
        String[][] items = {{"Pengguna", "users"}, {"Learning Path", "learning_paths"}, {"Modul", "modules"}, {"Lesson", "lessons"}, {"Lab", "labs"},
                {"Misi", "missions"}, {"Target", "lab_targets"}, {"Tools", "tools"}, {"Percobaan", "lab_attempts"}};
        for (String[] it : items) sb.append(String.format("%-14s: %d%n", it[0], db.count("SELECT COUNT(*) FROM " + it[1])));
        sb.append("\nLEADERBOARD\n");
        int i = 1;
        for (Map<String, Object> r : db.rows("SELECT full_name, xp FROM users WHERE role='PLAYER' ORDER BY xp DESC LIMIT 10"))
            sb.append(String.format("%2d. %-25s %d XP%n", i++, r.get("full_name"), ((Number) r.get("xp")).intValue()));
        return sb.toString();
    }

    public static void save(String text, File f) throws IOException {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) { w.write(text); }
    }
}
