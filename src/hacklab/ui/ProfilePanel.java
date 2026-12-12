package hacklab.ui;

import hacklab.core.*;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.io.*;
import java.util.Map;

/** Profil pemain: statistik, badge (diraih / terkunci), riwayat percobaan, dan ekspor laporan. */
public class ProfilePanel extends JPanel {
    public ProfilePanel(Player p) {
        super(new BorderLayout(0, 14)); setOpaque(false);
        DatabaseManager db = DatabaseManager.get();
        int xp = p.getXp();
        JPanel head = new JPanel(new BorderLayout()); head.setOpaque(false);
        JPanel l = new JPanel(); l.setOpaque(false); l.setLayout(new BoxLayout(l, BoxLayout.Y_AXIS));
        l.add(Theme.title(p.getFullName())); l.add(Theme.muted("@" + p.getUsername() + "   |   " + p.getEmail() + "   |   Rank: " + p.getRank() + "   |   " + String.format("%,d XP", xp)));
        head.add(l, BorderLayout.WEST);
        Theme.HButton exp = Theme.primary("Ekspor Laporan Saya");
        exp.addActionListener(e -> {
            JFileChooser fc = new JFileChooser(); fc.setSelectedFile(new File("hacklab-progress-" + p.getUsername() + ".txt"));
            if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try { ReportManager.save(ReportManager.playerReport(p.getId()), fc.getSelectedFile()); Theme.success(this, "Tersimpan", "Laporan disimpan ke:\n" + fc.getSelectedFile()); }
                catch (IOException ex) { Theme.error(this, "Gagal menyimpan", ex.getMessage()); }
            }
        });
        JPanel er = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6)); er.setOpaque(false); er.add(exp); head.add(er, BorderLayout.EAST);
        add(head, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(0, 3, 12, 12)); grid.setOpaque(false);
        for (Map<String, Object> b : db.rows("SELECT b.*, (SELECT COUNT(*) FROM user_badges ub WHERE ub.badge_id=b.id AND ub.user_id=?) AS earned FROM badges b ORDER BY b.id", p.getId())) {
            boolean earned = ((Number) b.get("earned")).intValue() > 0;
            Theme.Card c = new Theme.Card(earned ? Theme.CARD2 : Theme.CARD, 16); c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
            c.add(Theme.label((earned ? "\u2605 " : "\u2606 ") + b.get("name"), Theme.BASE.deriveFont(Font.BOLD, 15f), earned ? Theme.WARN : Theme.MUTED));
            c.add(Theme.label("<html><body style='width:200px'>" + Theme.esc((String) b.get("description")) + "</body></html>", Theme.BASE.deriveFont(12f), earned ? Theme.TEXT : Theme.MUTED));
            c.add(Theme.label(earned ? "DIPEROLEH" : "TERKUNCI", Theme.BASE.deriveFont(Font.BOLD, 10f), earned ? Theme.GREEN : Theme.MUTED));
            grid.add(c);
        }
        JPanel badges = new JPanel(new BorderLayout()); badges.setOpaque(false); badges.setBorder(new EmptyBorder(12, 0, 0, 0));
        JScrollPane bs = Theme.scroll(grid); bs.setBorder(null); bs.getViewport().setBackground(Theme.BG); badges.add(bs);
        CrudPanel hist = new CrudPanel("Riwayat Percobaan", "lab_attempts",
            "SELECT a.id, COALESCE(l.code,m.code) AS item, COALESCE(l.name,m.name) AS name, a.submitted_answer AS answer, IF(a.success=1,'BERHASIL','GAGAL') AS result, a.xp_earned, a.attempted_at FROM lab_attempts a LEFT JOIN labs l ON l.id=a.lab_id LEFT JOIN missions m ON m.id=a.mission_id WHERE a.user_id=" + p.getId() + " ORDER BY a.id DESC").readOnly();
        JTabbedPane tabs = new JTabbedPane(); tabs.setFont(Theme.BOLD); tabs.setBackground(Theme.BG); tabs.setForeground(Theme.TEXT);
        tabs.addTab("Badges", badges); tabs.addTab("Riwayat", hist);
        add(tabs, BorderLayout.CENTER);
    }
}
