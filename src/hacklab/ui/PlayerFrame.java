package hacklab.ui;

import hacklab.core.*;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.*;
import java.util.function.Supplier;

/** Jendela utama pemain: dashboard, materi, lab, misi, toolbox, profil, pengumuman. */
public class PlayerFrame extends JFrame {
    private final Player player;
    private final JPanel content = new JPanel(new BorderLayout());
    private final Map<String, Theme.NavButton> navs = new LinkedHashMap<>();
    private final Map<String, Supplier<JComponent>> menus = new LinkedHashMap<>();
    private final JLabel xpLabel = Theme.label("", Theme.BOLD, Theme.ACCENT), rankLabel = Theme.muted("");
    private final Theme.Bar rankBar = new Theme.Bar(0, Theme.ACCENT);

    public PlayerFrame(Player player) {
        super("HACKLAB - Player"); this.player = player;
        setDefaultCloseOperation(EXIT_ON_CLOSE); setSize(1280, 800); setMinimumSize(new Dimension(1050, 650)); setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG); setLayout(new BorderLayout());
        Runnable onProgress = this::refreshHeader;
        menus.put("Dashboard", () -> new PlayerDashboard(player, this::open));
        menus.put("Learning Paths", () -> new LearnPanel(player, onProgress));
        menus.put("Labs", () -> new ChallengePanel(player, "LAB", onProgress));
        menus.put("Mission Center", () -> new ChallengePanel(player, "MISSION", onProgress));
        menus.put("Toolbox (Practice)", ToolboxPanel::new);
        menus.put("Profile & Badges", () -> new ProfilePanel(player));
        menus.put("Announcements", AnnouncementsPanel::new);

        JPanel side = new JPanel(); side.setBackground(Theme.SIDEBAR); side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS)); side.setPreferredSize(new Dimension(250, 0));
        side.setBorder(new MatteBorder(0, 0, 0, 1, Theme.LINE));
        JPanel brand = new JPanel(); brand.setOpaque(false); brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS)); brand.setBorder(new EmptyBorder(22, 22, 16, 10)); brand.setAlignmentX(0f);
        brand.add(Theme.label("HACKLAB", Theme.BASE.deriveFont(Font.BOLD, 26f), Theme.ACCENT)); brand.add(Theme.label("PLAYER", Theme.BASE.deriveFont(Font.BOLD, 11f), Theme.MUTED));
        side.add(brand);
        int n = 1;
        for (String k : menus.keySet()) {
            Theme.NavButton b = new Theme.NavButton(String.format("%02d   %s", n++, k)); b.setAlignmentX(0f); b.addActionListener(e -> open(k)); navs.put(k, b); side.add(b);
        }
        side.add(Box.createVerticalGlue());
        JPanel foot = new JPanel(); foot.setOpaque(false); foot.setLayout(new BoxLayout(foot, BoxLayout.Y_AXIS)); foot.setBorder(new EmptyBorder(10, 20, 18, 20)); foot.setAlignmentX(0f);
        foot.add(Theme.label(player.getFullName(), Theme.BOLD, Theme.TEXT)); foot.add(rankLabel); foot.add(Box.createVerticalStrut(6)); foot.add(xpLabel); foot.add(Box.createVerticalStrut(4)); foot.add(rankBar);
        foot.add(Box.createVerticalStrut(12));
        Theme.HButton out = Theme.button("Logout"); out.addActionListener(e -> { Session.clear(); dispose(); new LoginFrame().setVisible(true); }); foot.add(out);
        side.add(foot);
        add(side, BorderLayout.WEST); content.setBackground(Theme.BG); add(content, BorderLayout.CENTER);
        refreshHeader(); open("Dashboard");
    }

    void refreshHeader() {
        try {
            int xp = player.getXp(); int[] r = ProgressManager.rankRange(xp);
            rankLabel.setText(ProgressManager.rankFor(xp)); xpLabel.setText(String.format("%,d XP", xp));
            rankBar.setValue(r[1] < 0 ? 100 : (int) (100.0 * (xp - r[0]) / (r[1] - r[0])));
        } catch (DatabaseException ignored) { }
    }

    void open(String key) {
        navs.forEach((k, b) -> b.setActive(k.equals(key)));
        content.removeAll();
        JPanel p = Theme.page();
        try { p.add(menus.get(key).get(), BorderLayout.CENTER); } catch (DatabaseException e) { p.add(Theme.label("Database error: " + e.getMessage(), Theme.BASE, Theme.DANGER)); }
        content.add(p); content.revalidate(); content.repaint(); refreshHeader();
    }
}
