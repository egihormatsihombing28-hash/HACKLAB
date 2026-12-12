package hacklab.ui;

import hacklab.core.*;
import javax.swing.*;
import java.awt.*;
import java.util.Map;
import java.util.function.Consumer;

/** Profil singkat, statistik, skill progress, pelajaran berikutnya, dan pengumuman terbaru. */
public class PlayerDashboard extends JPanel {
    public PlayerDashboard(Player p, Consumer<String> nav) {
        super(new BorderLayout(0, 16)); setOpaque(false);
        DatabaseManager db = DatabaseManager.get();
        int xp = p.getXp(); int[] range = ProgressManager.rankRange(xp);

        JPanel head = new JPanel(); head.setOpaque(false); head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.add(Theme.title("Selamat datang, " + p.getFullName().split(" ")[0])); head.add(Theme.muted("Lanjutkan perjalanan cybersecurity kamu."));
        head.add(Box.createVerticalStrut(14));

        Theme.Card prof = new Theme.Card(Theme.CARD2, 20); prof.setLayout(new BorderLayout(20, 0));
        JPanel pl = new JPanel(); pl.setOpaque(false); pl.setLayout(new BoxLayout(pl, BoxLayout.Y_AXIS));
        pl.add(Theme.label("PLAYER PROFILE", Theme.BASE.deriveFont(Font.BOLD, 11f), Theme.MUTED));
        pl.add(Theme.label("Cyber Learner  -  " + p.getUsername(), Theme.BASE.deriveFont(Font.BOLD, 20f), Theme.TEXT));
        pl.add(Theme.label("Rank: " + p.getRank() + "   |   Active Player", Theme.BASE.deriveFont(14f), Theme.ACCENT));
        JPanel pr = new JPanel(new BorderLayout(10, 0)); pr.setOpaque(false); pr.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        Theme.Bar rb = new Theme.Bar(range[1] < 0 ? 100 : (int) (100.0 * (xp - range[0]) / (range[1] - range[0])), Theme.ACCENT);
        pr.add(rb, BorderLayout.CENTER);
        pr.add(Theme.muted(range[1] < 0 ? "Rank tertinggi" : (range[1] - xp) + " XP menuju " + ProgressManager.rankFor(range[1])), BorderLayout.EAST);
        pl.add(pr); prof.add(pl, BorderLayout.CENTER);
        head.add(prof); head.add(Box.createVerticalStrut(14));

        JPanel stats = new JPanel(new GridLayout(1, 4, 14, 0)); stats.setOpaque(false);
        stats.add(Theme.statCard(String.format("%,d", xp), "Total Experience (XP)", Theme.ACCENT));
        stats.add(Theme.statCard(String.valueOf(ProgressManager.countDone(p.getId(), "LAB")), "Completed Labs", Theme.GREEN));
        stats.add(Theme.statCard(String.valueOf(ProgressManager.countDone(p.getId(), "MISSION")), "Completed Missions", Theme.WARN));
        stats.add(Theme.statCard(String.valueOf(db.count("SELECT COUNT(*) FROM user_badges WHERE user_id=?", p.getId())), "Badges Earned", Theme.ACCENT));
        head.add(stats);
        add(head, BorderLayout.NORTH);

        JPanel row = new JPanel(new GridLayout(1, 2, 14, 0)); row.setOpaque(false);
        Theme.Card skills = new Theme.Card(); skills.setLayout(new BoxLayout(skills, BoxLayout.Y_AXIS));
        skills.add(Theme.h2("Skill Progress")); skills.add(Box.createVerticalStrut(10));
        for (Map.Entry<String, Integer> e : ProgressManager.skillProgress(p.getId()).entrySet()) {
            JPanel r = new JPanel(new BorderLayout(10, 0)); r.setOpaque(false); r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            JLabel nm = Theme.label(e.getKey(), Theme.BASE, Theme.TEXT); nm.setPreferredSize(new Dimension(130, 20));
            r.add(nm, BorderLayout.WEST); r.add(new Theme.Bar(e.getValue(), Theme.GREEN), BorderLayout.CENTER); r.add(Theme.label(e.getValue() + "%", Theme.BOLD, Theme.GREEN), BorderLayout.EAST);
            skills.add(r); skills.add(Box.createVerticalStrut(8));
        }
        skills.add(Theme.muted("Persentase = lesson + lab selesai dibanding total konten area tersebut."));
        row.add(skills);

        Theme.Card right = new Theme.Card(); right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.add(Theme.h2("Lanjutkan Belajar")); right.add(Box.createVerticalStrut(6));
        Map<String, Object> next = db.row("SELECT l.id, l.title, m.title AS module FROM lessons l JOIN modules m ON m.id=l.module_id JOIN learning_paths pa ON pa.id=m.path_id "
            + "WHERE l.status='Published' AND m.status='Published' AND pa.status='Published' AND l.id NOT IN (SELECT item_id FROM user_progress WHERE user_id=? AND item_type='LESSON') ORDER BY pa.order_no, m.order_no, l.order_no LIMIT 1", p.getId());
        if (next == null) right.add(Theme.muted("Semua lesson yang tersedia sudah selesai. Coba lab dan misi!"));
        else {
            right.add(Theme.label((String) next.get("title"), Theme.BASE.deriveFont(Font.BOLD, 15f), Theme.ACCENT)); right.add(Theme.muted("Modul: " + next.get("module"))); right.add(Box.createVerticalStrut(8));
            Theme.HButton go = Theme.primary("Buka Materi"); go.addActionListener(e -> nav.accept("Learning Paths")); go.setAlignmentX(0f); right.add(go);
        }
        right.add(Box.createVerticalStrut(18)); right.add(Theme.h2("Pengumuman Terbaru")); right.add(Box.createVerticalStrut(6));
        Map<String, Object> an = db.row("SELECT title, message FROM announcements ORDER BY id DESC LIMIT 1");
        if (an == null) right.add(Theme.muted("Belum ada pengumuman."));
        else {
            right.add(Theme.label((String) an.get("title"), Theme.BOLD, Theme.TEXT));
            right.add(Theme.label("<html><body style='width:330px'>" + Theme.esc((String) an.get("message")) + "</body></html>", Theme.BASE, Theme.MUTED));
        }
        right.add(Box.createVerticalGlue());
        row.add(right);
        add(row, BorderLayout.CENTER);
    }
}
