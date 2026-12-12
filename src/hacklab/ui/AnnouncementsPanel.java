package hacklab.ui;

import hacklab.core.*;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.Map;

/** Daftar pengumuman dari admin. */
public class AnnouncementsPanel extends JPanel {
    public AnnouncementsPanel() {
        super(new BorderLayout(0, 12)); setOpaque(false);
        JPanel head = new JPanel(); head.setOpaque(false); head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.add(Theme.title("Announcements")); head.add(Theme.muted("Pengumuman terbaru dari admin HACKLAB."));
        add(head, BorderLayout.NORTH);
        JPanel box = new JPanel(); box.setOpaque(false); box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        for (Map<String, Object> a : DatabaseManager.get().rows("SELECT a.title, a.message, a.created_at, COALESCE(u.full_name,'Admin') AS author FROM announcements a LEFT JOIN users u ON u.id=a.created_by ORDER BY a.id DESC")) {
            Theme.Card c = new Theme.Card(); c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS)); c.setAlignmentX(0f); c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
            c.add(Theme.label((String) a.get("title"), Theme.BASE.deriveFont(Font.BOLD, 16f), Theme.ACCENT));
            c.add(Theme.muted(a.get("author") + "  |  " + a.get("created_at"))); c.add(Box.createVerticalStrut(6));
            c.add(Theme.label("<html><body style='width:650px'>" + Theme.esc((String) a.get("message")).replace("\n", "<br>") + "</body></html>", Theme.BASE, Theme.TEXT));
            box.add(c); box.add(Box.createVerticalStrut(12));
        }
        JScrollPane sp = Theme.scroll(box); sp.setBorder(null); sp.getViewport().setBackground(Theme.BG); add(sp, BorderLayout.CENTER);
    }
}
