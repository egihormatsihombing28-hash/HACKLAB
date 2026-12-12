package hacklab.ui;

import hacklab.core.*;
import hacklab.tools.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.html.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/** Dipakai untuk Labs (kind=LAB) dan Mission Center (kind=MISSION): daftar, detail, tools, jawaban, hint, solusi. */
public class ChallengePanel extends JPanel {
    private final Player player; private final String kind; private final Runnable onProgress; private final boolean lab;
    private final DatabaseManager db = DatabaseManager.get();
    private final DefaultListModel<Map<String, Object>> model = new DefaultListModel<>();
    private final JList<Map<String, Object>> list = new JList<>(model);
    private final JEditorPane detail = new JEditorPane();
    private final JPanel toolRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JTextField answer = Theme.field();
    private final Theme.HButton submit = Theme.primary("Kirim Jawaban"), hint = Theme.button("Hint"), solution = Theme.button("Penjelasan & Solusi");
    private Map<String, Object> cur; private boolean curDone, curLocked;

    public ChallengePanel(Player player, String kind, Runnable onProgress) {
        super(new BorderLayout(14, 0)); setOpaque(false);
        this.player = player; this.kind = kind; this.onProgress = onProgress; this.lab = kind.equals("LAB");

        list.setBackground(Theme.CARD); list.setFixedCellHeight(64); list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer((l, v, i, sel, f) -> {
            boolean done = ProgressManager.isDone(player.getId(), kind, id(v));
            boolean locked = !lab && !ProgressManager.isMissionUnlocked(player.getId(), v.get("prerequisite_lab_id"));
            JPanel p = new JPanel(new BorderLayout(8, 0)); p.setBackground(sel ? Theme.CARD2 : Theme.CARD); p.setBorder(new CompoundBorder(new MatteBorder(0, sel ? 4 : 0, 1, 0, sel ? Theme.ACCENT : Theme.LINE), new EmptyBorder(8, 12, 8, 12)));
            JPanel t = new JPanel(); t.setOpaque(false); t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
            t.add(Theme.label(v.get("code") + "  " + v.get("name"), Theme.BOLD, Theme.TEXT)); t.add(Theme.muted(v.get("difficulty") + "  |  " + v.get("xp_reward") + " XP"));
            p.add(t, BorderLayout.CENTER);
            p.add(Theme.label(done ? "DONE" : locked ? "LOCKED" : "OPEN", Theme.BASE.deriveFont(Font.BOLD, 11f), done ? Theme.GREEN : locked ? Theme.WARN : Theme.ACCENT), BorderLayout.EAST);
            return p;
        });
        list.addListSelectionListener(e -> { if (!e.getValueIsAdjusting() && list.getSelectedValue() != null) select(list.getSelectedValue()); });
        JScrollPane ls = Theme.scroll(list); ls.setPreferredSize(new Dimension(340, 0));
        JPanel left = new JPanel(new BorderLayout(0, 8)); left.setOpaque(false);
        left.add(Theme.h2(lab ? "Laboratorium Praktik" : "Mission Center"), BorderLayout.NORTH); left.add(ls, BorderLayout.CENTER); add(left, BorderLayout.WEST);

        detail.setEditable(false); detail.setContentType("text/html"); detail.setBackground(Theme.CARD);
        ((HTMLEditorKit) detail.getEditorKit()).getStyleSheet().addRule("body{color:#E5E7EB;font-family:SansSerif;font-size:14px;}h1{color:#22D3EE;font-size:21px;}h3{color:#34D399;font-size:14px;margin-bottom:0px;}p{margin-top:3px;}li{margin-bottom:3px;}.m{color:#94A3B8;}.q{color:#FBBF24;}");
        detail.setText("<html><body><h1>" + (lab ? "Pilih sebuah lab" : "Pilih sebuah misi") + "</h1><p class='m'>Percobaan tidak dibatasi. XP diberikan pada penyelesaian pertama; kamu boleh mengulang kapan saja.</p></body></html>");

        toolRow.setOpaque(false);
        answer.putClientProperty("JTextField.placeholderText", "Ketik jawaban akhir...");
        submit.addActionListener(e -> submitAnswer()); answer.addActionListener(e -> submitAnswer());
        hint.addActionListener(e -> { if (cur != null) Theme.info(this, "Hint", orDash((String) cur.get("hint"))); });
        solution.addActionListener(e -> {
            if (cur == null) return;
            if (curDone) Theme.info(this, "Penjelasan & Solusi", orDash((String) cur.get("solution")));
            else Theme.info(this, "Belum tersedia", "Penjelasan dan solusi dibuka setelah kamu menyelesaikan " + (lab ? "lab" : "misi") + " ini.");
        });
        JPanel act = new JPanel(new BorderLayout(8, 8)); act.setOpaque(false);
        JPanel row2 = new JPanel(new BorderLayout(8, 0)); row2.setOpaque(false); row2.add(answer, BorderLayout.CENTER);
        JPanel bt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0)); bt.setOpaque(false); bt.add(hint); bt.add(solution); bt.add(submit); row2.add(bt, BorderLayout.EAST);
        act.add(toolRow, BorderLayout.NORTH); act.add(row2, BorderLayout.SOUTH);
        JPanel right = new JPanel(new BorderLayout(0, 10)); right.setOpaque(false); right.add(Theme.scroll(detail), BorderLayout.CENTER); right.add(act, BorderLayout.SOUTH);
        add(right, BorderLayout.CENTER);
        setActions(false); reload(null);
    }

    private static String orDash(String s) { return s == null || s.isEmpty() ? "-" : s; }
    private static int id(Map<String, Object> m) { return ((Number) m.get("id")).intValue(); }
    private void setActions(boolean on) { submit.setEnabled(on); hint.setEnabled(on); solution.setEnabled(on); answer.setEnabled(on); }

    private void reload(Integer keep) {
        model.clear();
        for (Map<String, Object> r : db.rows("SELECT * FROM " + (lab ? "labs" : "missions") + " WHERE status='Published' ORDER BY code")) model.addElement(r);
        if (keep != null) for (int i = 0; i < model.size(); i++) if (id(model.get(i)) == keep) list.setSelectedIndex(i);
    }

    private void select(Map<String, Object> row) {
        cur = row; int uid = player.getId();
        curDone = ProgressManager.isDone(uid, kind, id(row));
        curLocked = !lab && !ProgressManager.isMissionUnlocked(uid, row.get("prerequisite_lab_id"));
        StringBuilder h = new StringBuilder("<html><body><h1>" + Theme.esc((String) row.get("name")) + "</h1><p class='m'>" + row.get("code") + " &nbsp;|&nbsp; " + row.get("difficulty") + " &nbsp;|&nbsp; " + row.get("xp_reward") + " XP"
            + (curDone ? " &nbsp;|&nbsp; <b style='color:#34D399'>SELESAI</b>" : "") + "</p>");
        if (curLocked) {
            Map<String, Object> pre = db.row("SELECT code, name FROM labs WHERE id=?", row.get("prerequisite_lab_id"));
            h.append("<h3>TERKUNCI</h3><p>Selesaikan lab prasyarat terlebih dahulu: <b>").append(pre == null ? "-" : pre.get("code") + " - " + Theme.esc((String) pre.get("name"))).append("</b></p></body></html>");
            detail.setText(h.toString()); toolRow.removeAll(); toolRow.revalidate(); toolRow.repaint(); setActions(false); hint.setEnabled(false); return;
        }
        if (lab) { sec(h, "Deskripsi", row.get("description")); sec(h, "Skenario", row.get("scenario")); sec(h, "Tujuan praktikum", row.get("objective")); }
        else { sec(h, "Cerita", row.get("story")); sec(h, "Objective", row.get("objective")); sec(h, "Pengetahuan yang dibutuhkan", row.get("required_knowledge")); }
        List<Map<String, Object>> steps = db.rows("SELECT instruction FROM " + (lab ? "lab_steps WHERE lab_id=?" : "mission_steps WHERE mission_id=?") + " ORDER BY step_no", row.get("id"));
        if (!steps.isEmpty()) { h.append("<h3>Langkah-langkah</h3><ol>"); for (Map<String, Object> s : steps) h.append("<li>").append(Theme.esc((String) s.get("instruction"))).append("</li>"); h.append("</ol>"); }
        List<Map<String, Object>> tg = lab ? db.rows("SELECT name, simulated_ip FROM lab_targets WHERE id=?", row.get("target_id"))
            : db.rows("SELECT DISTINCT t.name, t.simulated_ip FROM mission_steps s JOIN lab_targets t ON t.id=s.target_id WHERE s.mission_id=?", row.get("id"));
        if (!tg.isEmpty()) { h.append("<h3>Target simulasi</h3><p>"); for (Map<String, Object> t : tg) h.append(t.get("name")).append(" (").append(t.get("simulated_ip")).append(")&nbsp; "); h.append("</p>"); }
        if (lab) sec(h, "Hasil yang diharapkan", row.get("expected_result"));
        if (row.get("question") != null) h.append("<h3>Pertanyaan akhir</h3><p class='q'><b>").append(Theme.esc((String) row.get("question"))).append("</b></p>");
        if (curDone) { h.append("<h3>Penjelasan & solusi</h3><p>").append(Theme.esc(orDash((String) row.get("solution")))).append("</p>"); }
        detail.setText(h.append("</body></html>").toString()); detail.setCaretPosition(0);

        toolRow.removeAll();
        List<Map<String, Object>> tools = lab ? db.rows("SELECT id, name, tool_class FROM tools WHERE id=? AND status='Active'", row.get("tool_id"))
            : db.rows("SELECT DISTINCT t.id, t.name, t.tool_class FROM mission_steps s JOIN tools t ON t.id=s.tool_id WHERE s.mission_id=? AND t.status='Active'", row.get("id"));
        for (Map<String, Object> t : tools) {
            Theme.HButton b = Theme.button("Open Tool: " + t.get("name")); b.addActionListener(e -> openTool((String) t.get("tool_class"))); toolRow.add(b);
        }
        toolRow.revalidate(); toolRow.repaint(); setActions(true); answer.setText("");
    }

    private static void sec(StringBuilder h, String title, Object body) {
        if (body == null || body.toString().isEmpty()) return;
        h.append("<h3>").append(title).append("</h3><p>").append(Theme.esc(body.toString()).replace("\n", "<br>")).append("</p>");
    }

    private void openTool(String cls) {
        try {
            Tool t = ToolFactory.create(cls);
            JDialog d = new JDialog(SwingUtilities.getWindowAncestor(this), t.getName(), Dialog.ModalityType.MODELESS);
            d.setContentPane(t.createPanel()); d.setSize(980, 660); d.setLocationRelativeTo(this); d.setVisible(true);
        } catch (IllegalArgumentException | DatabaseException e) { Theme.error(this, "Tool tidak dapat dibuka", e.getMessage()); }
    }

    private void submitAnswer() {
        if (cur == null || curLocked) return;
        String a = answer.getText().trim();
        if (a.isEmpty()) { Theme.info(this, "Jawaban kosong", "Ketik jawaban terlebih dahulu."); return; }
        try {
            int idv = id(cur);
            ProgressManager.Result r = ProgressManager.submitChallenge(player.getId(), kind, idv, a);
            if (r.correct) {
                StringBuilder sb = new StringBuilder(r.firstTime ? "Benar! +" + r.xpEarned + " XP." : "Benar! (sudah pernah diselesaikan, XP tidak bertambah - tetapi latihan ulang tetap bagus.)");
                for (String b : r.newBadges) sb.append("\nBadge baru: ").append(b);
                Theme.success(this, "Berhasil", sb.toString());
            } else Theme.info(this, "Belum tepat", "Jawaban belum sesuai. Gunakan tools, baca ulang materi, atau minta hint - percobaan tidak dibatasi.");
            onProgress.run();
            list.setSelectedValue(null, false); reload(idv);
        } catch (DatabaseException e) { Theme.error(this, "Database error", e.getMessage()); }
    }
}
