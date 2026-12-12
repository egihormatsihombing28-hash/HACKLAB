package hacklab.core;

import java.util.*;

/** XP tanpa batas, rank, skill progress, badge, dan pembukaan misi. */
public final class ProgressManager {
    private static final DatabaseManager db = DatabaseManager.get();
    public static final String[] SKILLS = {"Networking", "Linux", "Web Security", "Defensive Security"};
    private static final int[] RANK_XP = {0, 500, 1000, 3000, 6000, 10000};
    private static final String[] RANK_NAME = {"Cyber Learner", "Terminal Apprentice", "Network Explorer", "Security Analyst", "Threat Hunter", "Cyber Master"};
    public static final int LESSON_XP = 10;

    private ProgressManager() {}

    /** Hasil pengiriman jawaban lab / misi. */
    public static final class Result {
        public boolean correct, firstTime;
        public int xpEarned;
        public List<String> newBadges = new ArrayList<>();
    }

    public static int rankIndex(int xp) {
        int idx = 0;
        for (int i = 0; i < RANK_XP.length; i++) if (xp >= RANK_XP[i]) idx = i;
        return idx;
    }
    public static String rankFor(int xp) { return RANK_NAME[rankIndex(xp)]; }
    /** XP awal rank sekarang dan rank berikutnya (-1 jika sudah rank tertinggi). */
    public static int[] rankRange(int xp) {
        int i = rankIndex(xp);
        return new int[]{RANK_XP[i], i + 1 < RANK_XP.length ? RANK_XP[i + 1] : -1};
    }

    public static void log(int userId, String action, String detail) {
        try { db.execute("INSERT INTO activity_logs (user_id, action, detail) VALUES (?,?,?)", userId == 0 ? null : userId, action, detail); }
        catch (DatabaseException ignored) { /* log tidak boleh menggagalkan proses utama */ }
    }

    public static int getXp(int userId) { return (int) db.count("SELECT xp FROM users WHERE id=?", userId); }

    public static boolean isDone(int userId, String type, int itemId) {
        return db.count("SELECT COUNT(*) FROM user_progress WHERE user_id=? AND item_type=? AND item_id=?", userId, type, itemId) > 0;
    }

    public static long countDone(int userId, String type) {
        return db.count("SELECT COUNT(*) FROM user_progress WHERE user_id=? AND item_type=?", userId, type);
    }

    private static void awardXp(int userId, int xp) { db.execute("UPDATE users SET xp = xp + ? WHERE id=?", xp, userId); }

    /** Menandai lesson selesai. XP hanya diberikan sekali; lesson tetap bisa dibuka lagi. */
    public static Result completeLesson(int userId, int lessonId) {
        Result r = new Result();
        r.correct = true;
        if (!isDone(userId, "LESSON", lessonId)) {
            db.execute("INSERT INTO user_progress (user_id,item_type,item_id) VALUES (?,?,?)", userId, "LESSON", lessonId);
            awardXp(userId, LESSON_XP);
            r.firstTime = true; r.xpEarned = LESSON_XP;
            log(userId, "LESSON_DONE", "Lesson #" + lessonId + " selesai (+" + LESSON_XP + " XP)");
            r.newBadges = checkBadges(userId);
        }
        return r;
    }

    /** Kirim jawaban lab/misi. Percobaan tidak terbatas; XP diberikan pada penyelesaian pertama. */
    public static Result submitChallenge(int userId, String type, int id, String answer) {
        boolean lab = type.equals("LAB");
        Map<String, Object> row = db.row("SELECT answer_key, xp_reward FROM " + (lab ? "labs" : "missions") + " WHERE id=?", id);
        if (row == null) throw new IllegalArgumentException("Data tidak ditemukan.");
        Result r = new Result();
        r.correct = matches((String) row.get("answer_key"), answer);
        if (r.correct && !isDone(userId, type, id)) {
            r.firstTime = true;
            r.xpEarned = ((Number) row.get("xp_reward")).intValue();
            db.execute("INSERT INTO user_progress (user_id,item_type,item_id) VALUES (?,?,?)", userId, type, id);
            awardXp(userId, r.xpEarned);
        }
        db.execute("INSERT INTO lab_attempts (user_id, lab_id, mission_id, submitted_answer, success, xp_earned) VALUES (?,?,?,?,?,?)",
                userId, lab ? id : null, lab ? null : id, answer.length() > 250 ? answer.substring(0, 250) : answer, r.correct ? 1 : 0, r.xpEarned);
        log(userId, type + (r.correct ? "_PASS" : "_TRY"), type + " #" + id + (r.correct ? " benar (+" + r.xpEarned + " XP)" : " jawaban belum tepat"));
        if (r.firstTime) r.newBadges = checkBadges(userId);
        return r;
    }

    static boolean matches(String key, String answer) {
        if (key == null || answer == null) return false;
        String a = answer.trim().toLowerCase().replaceAll("\\s+", " ");
        for (String k : key.split("\\|")) if (k.trim().toLowerCase().equals(a)) return true;
        return false;
    }

    public static List<String> checkBadges(int userId) {
        List<String> got = new ArrayList<>();
        int xp = getXp(userId);
        long lessons = countDone(userId, "LESSON"), labs = countDone(userId, "LAB"), missions = countDone(userId, "MISSION");
        for (Map<String, Object> b : db.rows("SELECT * FROM badges WHERE id NOT IN (SELECT badge_id FROM user_badges WHERE user_id=?)", userId)) {
            int need = ((Number) b.get("rule_value")).intValue();
            String t = (String) b.get("rule_type");
            long have = t.equals("XP") ? xp : t.equals("LESSONS") ? lessons : t.equals("LABS") ? labs : missions;
            if (have >= need) {
                db.execute("INSERT IGNORE INTO user_badges (user_id,badge_id) VALUES (?,?)", userId, b.get("id"));
                got.add((String) b.get("name"));
                log(userId, "BADGE", "Badge diperoleh: " + b.get("name"));
            }
        }
        return got;
    }

    /** Persentase penguasaan materi per skill (lesson + lab yang selesai / total yang dipublikasikan). */
    public static Map<String, Integer> skillProgress(int userId) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (String s : SKILLS) {
            long lessonTotal = db.count("SELECT COUNT(*) FROM lessons l JOIN modules m ON m.id=l.module_id JOIN learning_paths p ON p.id=m.path_id WHERE p.skill_area=? AND l.status='Published'", s);
            long lessonDone = db.count("SELECT COUNT(*) FROM user_progress up JOIN lessons l ON up.item_type='LESSON' AND up.item_id=l.id JOIN modules m ON m.id=l.module_id JOIN learning_paths p ON p.id=m.path_id WHERE up.user_id=? AND p.skill_area=?", userId, s);
            long labTotal = db.count("SELECT COUNT(*) FROM labs l JOIN modules m ON m.id=l.module_id JOIN learning_paths p ON p.id=m.path_id WHERE p.skill_area=? AND l.status='Published'", s);
            long labDone = db.count("SELECT COUNT(*) FROM user_progress up JOIN labs l ON up.item_type='LAB' AND up.item_id=l.id JOIN modules m ON m.id=l.module_id JOIN learning_paths p ON p.id=m.path_id WHERE up.user_id=? AND p.skill_area=?", userId, s);
            long total = lessonTotal + labTotal;
            m.put(s, total == 0 ? 0 : (int) Math.round(100.0 * (lessonDone + labDone) / total));
        }
        return m;
    }

    /** Misi terbuka jika lab prasyaratnya sudah diselesaikan. */
    public static boolean isMissionUnlocked(int userId, Object prerequisiteLabId) {
        return prerequisiteLabId == null || isDone(userId, "LAB", ((Number) prerequisiteLabId).intValue());
    }
}
