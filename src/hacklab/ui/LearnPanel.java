package hacklab.ui;

import hacklab.core.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.html.*;
import javax.swing.tree.*;
import java.awt.*;
import java.io.File;
import java.util.*;
import java.util.List;

/** Pohon Path > Modul > Lesson di kiri dan pembaca materi di kanan. Materi selesai tetap bisa dibuka lagi. */
public class LearnPanel extends JPanel {
    private static final class Node {
        final String type, label; final int id; boolean done;
        Node(String type, int id, String label, boolean done) { this.type = type; this.id = id; this.label = label; this.done = done; }
        @Override public String toString() { return (done ? "\u2713 " : "") + label; }
    }

    private final Player player; private final Runnable onProgress;
    private final JTree tree; private final JEditorPane view = new JEditorPane();
    private final Theme.HButton complete = Theme.primary("Tandai Selesai (+" + ProgressManager.LESSON_XP + " XP)");
    private Node current;

    public LearnPanel(Player player, Runnable onProgress) {
        super(new BorderLayout(14, 0)); setOpaque(false); this.player = player; this.onProgress = onProgress;
        DatabaseManager db = DatabaseManager.get();
        Set<Integer> done = new HashSet<>();
        for (Map<String, Object> r : db.rows("SELECT item_id FROM user_progress WHERE user_id=? AND item_type='LESSON'", player.getId())) done.add(((Number) r.get("item_id")).intValue());

        DefaultMutableTreeNode root = new DefaultMutableTreeNode("root");
        for (Map<String, Object> p : db.rows("SELECT id, code, title FROM learning_paths WHERE status='Published' ORDER BY order_no")) {
            DefaultMutableTreeNode pn = new DefaultMutableTreeNode(new Node("PATH", ((Number) p.get("id")).intValue(), p.get("code") + "  " + p.get("title"), false));
            List<Map<String, Object>> mods = db.rows("SELECT id, title FROM modules WHERE path_id=? AND status='Published' ORDER BY order_no", p.get("id"));
            if (mods.isEmpty()) pn.add(new DefaultMutableTreeNode(new Node("EMPTY", 0, "(materi segera ditambahkan admin)", false)));
            for (Map<String, Object> m : mods) {
                DefaultMutableTreeNode mn = new DefaultMutableTreeNode(new Node("MODULE", ((Number) m.get("id")).intValue(), (String) m.get("title"), false));
                for (Map<String, Object> l : db.rows("SELECT id, title FROM lessons WHERE module_id=? AND status='Published' ORDER BY order_no", m.get("id"))) {
                    int id = ((Number) l.get("id")).intValue();
                    mn.add(new DefaultMutableTreeNode(new Node("LESSON", id, (String) l.get("title"), done.contains(id))));
                }
                pn.add(mn);
            }
            root.add(pn);
        }
        tree = new JTree(root); tree.setRootVisible(false); tree.setShowsRootHandles(true); tree.setBackground(Theme.CARD); tree.setRowHeight(28);
        DefaultTreeCellRenderer rd = new DefaultTreeCellRenderer() {
            @Override public Component getTreeCellRendererComponent(JTree t, Object v, boolean s, boolean e, boolean leaf, int row, boolean f) {
                JLabel l = (JLabel) super.getTreeCellRendererComponent(t, v, s, e, leaf, row, f);
                Object u = ((DefaultMutableTreeNode) v).getUserObject(); Node n = u instanceof Node ? (Node) u : null;
                l.setBackground(s ? Theme.CARD2 : Theme.CARD); l.setOpaque(true); l.setBorder(new EmptyBorder(2, 4, 2, 4));
                l.setForeground(n == null ? Theme.TEXT : n.type.equals("EMPTY") ? Theme.MUTED : n.done ? Theme.GREEN : n.type.equals("PATH") ? Theme.ACCENT : Theme.TEXT);
                l.setFont(n != null && n.type.equals("PATH") ? Theme.BOLD : Theme.BASE); return l;
            }
        };
        rd.setLeafIcon(null); rd.setOpenIcon(null); rd.setClosedIcon(null); tree.setCellRenderer(rd);
        tree.addTreeSelectionListener(e -> {
            DefaultMutableTreeNode sel = (DefaultMutableTreeNode) tree.getLastSelectedPathComponent();
            if (sel != null && sel.getUserObject() instanceof Node && ((Node) sel.getUserObject()).type.equals("LESSON")) show((Node) sel.getUserObject());
        });
        for (int i = 0; i < Math.min(tree.getRowCount(), 3); i++) tree.expandRow(i);

        JScrollPane ts = Theme.scroll(tree); ts.setPreferredSize(new Dimension(330, 0));
        JPanel left = new JPanel(new BorderLayout(0, 8)); left.setOpaque(false); left.add(Theme.h2("Kurikulum HACKLAB"), BorderLayout.NORTH); left.add(ts, BorderLayout.CENTER);
        add(left, BorderLayout.WEST);

        view.setEditable(false); view.setContentType("text/html"); view.setBackground(Theme.CARD);
        StyleSheet css = ((HTMLEditorKit) view.getEditorKit()).getStyleSheet();
        css.addRule("body{color:#E5E7EB;font-family:SansSerif;font-size:14px;}h1{color:#22D3EE;font-size:22px;}p{margin-top:6px;}.m{color:#94A3B8;}.k{color:#FBBF24;}");
        view.setText(welcome());
        complete.setEnabled(false);
        complete.addActionListener(e -> finish());
        JPanel right = new JPanel(new BorderLayout(0, 10)); right.setOpaque(false);
        right.add(Theme.scroll(view), BorderLayout.CENTER);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0)); bar.setOpaque(false); bar.add(complete);
        right.add(bar, BorderLayout.SOUTH); add(right, BorderLayout.CENTER);
    }

    private String welcome() {
        return "<html><body><h1>Pilih sebuah lesson</h1><p class='m'>Buka path di sebelah kiri, lalu pilih lesson untuk mulai membaca. Lesson yang sudah selesai ditandai &#10003; dan tetap bisa dibuka kapan saja.</p></body></html>";
    }

    private void show(Node n) {
        Map<String, Object> l = DatabaseManager.get().row("SELECT l.*, m.title AS module FROM lessons l JOIN modules m ON m.id=l.module_id WHERE l.id=?", n.id);
        if (l == null) return;
        current = n;
        StringBuilder h = new StringBuilder("<html><body><h1>" + Theme.esc((String) l.get("title")) + "</h1><p class='m'>Modul: " + Theme.esc((String) l.get("module"))
            + " &nbsp;|&nbsp; " + l.get("content_type") + " &nbsp;|&nbsp; " + l.get("est_minutes") + " menit</p>");
        String img = (String) l.get("image");
        if (img != null && !img.isEmpty()) { File f = new File("assets", img); if (f.exists()) h.append("<p><img src='").append(f.toURI()).append("' width='520'></p>"); }
        h.append("<p>").append(Theme.esc((String) l.get("content")).replace("\n", "<br>")).append("</p>");
        String kt = (String) l.get("key_terms");
        if (kt != null && !kt.isEmpty()) h.append("<p class='k'><b>Key terms:</b> ").append(Theme.esc(kt)).append("</p>");
        view.setText(h.append("</body></html>").toString()); view.setCaretPosition(0);
        complete.setEnabled(true); complete.setText(n.done ? "Sudah selesai \u2713 (buka kembali kapan saja)" : "Tandai Selesai (+" + ProgressManager.LESSON_XP + " XP)");
        complete.setEnabled(!n.done);
    }

    private void finish() {
        if (current == null) return;
        try {
            ProgressManager.Result r = ProgressManager.completeLesson(player.getId(), current.id);
            current.done = true; tree.repaint(); complete.setText("Sudah selesai \u2713 (buka kembali kapan saja)"); complete.setEnabled(false);
            if (r.firstTime) {
                StringBuilder sb = new StringBuilder("Lesson selesai! +" + r.xpEarned + " XP.");
                for (String b : r.newBadges) sb.append("\nBadge baru: ").append(b);
                Theme.success(this, "Bagus!", sb.toString());
            }
            onProgress.run();
        } catch (DatabaseException e) { Theme.error(this, "Database error", e.getMessage()); }
    }
}
