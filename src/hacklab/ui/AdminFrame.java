package hacklab.ui;

import hacklab.core.*;
import hacklab.ui.CrudPanel.Field;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;

/** Jendela Admin: sidebar 12 menu + area konten. Setiap menu dibangun ulang saat dibuka agar data selalu segar. */
public class AdminFrame extends JFrame {
    private static final String[] DIFF = {"Beginner", "Beginner-Intermediate", "Intermediate", "Intermediate-Advanced", "Advanced"};
    private static final String[] STATUS = {"Published", "Draft"};
    private final JPanel content = new JPanel(new BorderLayout());
    private final Map<String, Theme.NavButton> navs = new LinkedHashMap<>();
    private final Map<String, Supplier<JComponent>> menus = new LinkedHashMap<>();

    public AdminFrame(User admin) {
        super("HACKLAB - Admin Panel"); setDefaultCloseOperation(EXIT_ON_CLOSE); setSize(1280, 800); setMinimumSize(new Dimension(1050, 650)); setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG); setLayout(new BorderLayout());
        registerMenus();

        JPanel side = new JPanel(); side.setBackground(Theme.SIDEBAR); side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS)); side.setPreferredSize(new Dimension(250, 0));
        side.setBorder(new MatteBorder(0, 0, 0, 1, Theme.LINE));
        JPanel brand = new JPanel(); brand.setOpaque(false); brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS)); brand.setBorder(new EmptyBorder(22, 22, 16, 10)); brand.setAlignmentX(0f);
        brand.add(Theme.label("HACKLAB", Theme.BASE.deriveFont(Font.BOLD, 26f), Theme.ACCENT));
        brand.add(Theme.label("ADMIN PANEL", Theme.BASE.deriveFont(Font.BOLD, 11f), Theme.MUTED));
        side.add(brand);
        int n = 1;
        for (String k : menus.keySet()) {
            Theme.NavButton b = new Theme.NavButton(String.format("%02d   %s", n++, k)); b.setAlignmentX(0f);
            b.addActionListener(e -> open(k)); navs.put(k, b); side.add(b);
        }
        side.add(Box.createVerticalGlue());
        JPanel foot = new JPanel(); foot.setOpaque(false); foot.setLayout(new BoxLayout(foot, BoxLayout.Y_AXIS)); foot.setBorder(new EmptyBorder(10, 20, 18, 20)); foot.setAlignmentX(0f);
        foot.add(Theme.label(admin.getFullName(), Theme.BOLD, Theme.TEXT)); foot.add(Theme.muted(admin.getRoleLabel())); foot.add(Box.createVerticalStrut(10));
        Theme.HButton out = Theme.button("Logout"); out.addActionListener(e -> { Session.clear(); dispose(); new LoginFrame().setVisible(true); }); foot.add(out);
        side.add(foot);
        add(side, BorderLayout.WEST); content.setBackground(Theme.BG); add(content, BorderLayout.CENTER);
        open("Dashboard");
    }

    private void open(String key) {
        navs.forEach((k, b) -> b.setActive(k.equals(key)));
        content.removeAll();
        JPanel p = Theme.page();
        try { p.add(menus.get(key).get(), BorderLayout.CENTER); } catch (DatabaseException e) { p.add(Theme.label("Database error: " + e.getMessage(), Theme.BASE, Theme.DANGER)); }
        content.add(p); content.revalidate(); content.repaint();
    }

    private static JComponent tabs(String[] names, JComponent... comps) {
        JTabbedPane t = new JTabbedPane(); t.setBackground(Theme.BG); t.setForeground(Theme.TEXT); t.setFont(Theme.BOLD);
        for (int i = 0; i < names.length; i++) t.addTab(names[i], comps[i]);
        return t;
    }

    private void registerMenus() {
        menus.put("Dashboard", this::dashboard);
        menus.put("User Management", () -> new CrudPanel("User", "users", "SELECT id, username, full_name, email, role, status, xp, created_at FROM users ORDER BY id",
            Field.text("username", "Username", true), Field.text("full_name", "Nama lengkap", true), Field.text("email", "Email", false),
            Field.combo("role", "Role", "PLAYER", "ADMIN"), Field.combo("status", "Status", "Active", "Suspended"), Field.number("xp", "XP"), Field.password("password_hash", "Password")));
        menus.put("Learning Paths", () -> new CrudPanel("Learning Path", "learning_paths", "SELECT id, code, title, difficulty, skill_area, order_no, status FROM learning_paths ORDER BY order_no",
            Field.text("code", "Path Code (mis. PATH-001)", true), Field.text("title", "Path Title", true), Field.area("description", "Description", 3), Field.combo("difficulty", "Difficulty", DIFF),
            Field.combo("skill_area", "Skill Area (untuk skill progress)", "General", "Networking", "Linux", "Web Security", "Defensive Security"),
            Field.text("thumbnail", "Thumbnail (nama file)", false), Field.number("order_no", "Order Number"), Field.combo("status", "Status", STATUS)));
        menus.put("Module Management", () -> new CrudPanel("Module", "modules",
            "SELECT m.id, m.code, m.title, p.title AS path, m.duration_min, m.order_no, m.status FROM modules m JOIN learning_paths p ON p.id=m.path_id ORDER BY p.order_no, m.order_no",
            Field.text("code", "Module Code", true), Field.text("title", "Module Title", true),
            Field.fk("path_id", "Learning Path", "SELECT id, CONCAT(code,' - ',title) AS label FROM learning_paths ORDER BY order_no", true),
            Field.area("description", "Description", 3), Field.area("objectives", "Learning Objectives", 3),
            Field.fk("prerequisite_module_id", "Prerequisite Module", "SELECT id, CONCAT(code,' - ',title) AS label FROM modules ORDER BY code", false),
            Field.number("duration_min", "Estimated Duration (menit)"), Field.number("order_no", "Order Number"), Field.combo("status", "Publication Status", STATUS)));
        menus.put("Lesson Management", () -> new CrudPanel("Lesson", "lessons",
            "SELECT l.id, l.title, m.title AS module, l.content_type, l.est_minutes, l.order_no, l.status FROM lessons l JOIN modules m ON m.id=l.module_id ORDER BY m.id, l.order_no",
            Field.text("title", "Lesson Title", true), Field.fk("module_id", "Module", "SELECT id, CONCAT(code,' - ',title) AS label FROM modules ORDER BY code", true),
            Field.combo("content_type", "Content Type", "Theory", "Illustration", "Case Study", "Video", "Glossary", "Knowledge Check"),
            Field.area("content", "Content (editor materi)", 12).required(), Field.text("image", "Image (nama file di folder assets/)", false),
            Field.text("key_terms", "Key Terms (pisahkan koma)", false), Field.number("est_minutes", "Estimated Time (menit)"), Field.number("order_no", "Order Number"), Field.combo("status", "Status", STATUS)));
        menus.put("Lab Management", () -> tabs(new String[]{"Labs", "Lab Steps"},
            new CrudPanel("Lab", "labs", "SELECT l.id, l.code, l.name, m.title AS module, l.lab_type, l.difficulty, l.xp_reward, l.status FROM labs l LEFT JOIN modules m ON m.id=l.module_id ORDER BY l.code",
                Field.text("code", "Lab Code", true), Field.text("name", "Lab Name", true), Field.fk("module_id", "Module", "SELECT id, CONCAT(code,' - ',title) AS label FROM modules ORDER BY code", false),
                Field.combo("lab_type", "Lab Type", "Guided Practice", "Free Practice", "Challenge Lab"), Field.combo("difficulty", "Difficulty", DIFF),
                Field.area("description", "Description", 2), Field.area("objective", "Objective", 2), Field.area("scenario", "Scenario", 3),
                Field.fk("target_id", "Target Environment", "SELECT id, CONCAT(code,' - ',name) AS label FROM lab_targets ORDER BY code", false),
                Field.fk("tool_id", "Available Tool", "SELECT id, name AS label FROM tools ORDER BY code", false),
                Field.area("expected_result", "Expected Result", 2), Field.area("hint", "Hint", 2), Field.area("solution", "Penjelasan & Solusi", 3),
                Field.text("question", "Pertanyaan akhir", false), Field.text("answer_key", "Kunci jawaban (pisahkan dengan |)", false),
                Field.number("xp_reward", "XP Reward"), Field.combo("status", "Status", STATUS)),
            new CrudPanel("Lab Step", "lab_steps", "SELECT s.id, l.code AS lab, s.step_no, s.instruction FROM lab_steps s JOIN labs l ON l.id=s.lab_id ORDER BY l.code, s.step_no",
                Field.fk("lab_id", "Lab", "SELECT id, CONCAT(code,' - ',name) AS label FROM labs ORDER BY code", true), Field.number("step_no", "Step Number"), Field.area("instruction", "Instruction", 3).required())));
        menus.put("Mission Management", () -> tabs(new String[]{"Missions", "Mission Steps"},
            new CrudPanel("Mission", "missions", "SELECT id, code, name, category, difficulty, xp_reward, status FROM missions ORDER BY code",
                Field.text("code", "Mission Code", true), Field.text("name", "Mission Name", true),
                Field.combo("category", "Category", "Network Security", "Password Security", "Web Security", "Defensive Security", "Incident Response", "Linux", "General"),
                Field.combo("difficulty", "Difficulty", DIFF), Field.area("story", "Story", 3), Field.area("objective", "Objective", 2), Field.text("required_knowledge", "Required Knowledge", false),
                Field.fk("prerequisite_lab_id", "Prerequisite (Lab)", "SELECT id, CONCAT(code,' - ',name) AS label FROM labs ORDER BY code", false),
                Field.area("hint", "Hint", 2), Field.area("solution", "Penjelasan & Solusi", 3), Field.text("question", "Pertanyaan akhir", false),
                Field.text("answer_key", "Kunci jawaban (pisahkan dengan |)", false), Field.number("xp_reward", "XP Reward"), Field.combo("status", "Status", STATUS)),
            new CrudPanel("Mission Step", "mission_steps", "SELECT s.id, m.code AS mission, s.step_no, s.instruction, t.name AS target, tl.name AS tool FROM mission_steps s JOIN missions m ON m.id=s.mission_id LEFT JOIN lab_targets t ON t.id=s.target_id LEFT JOIN tools tl ON tl.id=s.tool_id ORDER BY m.code, s.step_no",
                Field.fk("mission_id", "Mission", "SELECT id, CONCAT(code,' - ',name) AS label FROM missions ORDER BY code", true), Field.number("step_no", "Step Number"), Field.area("instruction", "Instruction", 3).required(),
                Field.fk("target_id", "Target", "SELECT id, CONCAT(code,' - ',name) AS label FROM lab_targets ORDER BY code", false),
                Field.fk("tool_id", "Tool", "SELECT id, name AS label FROM tools ORDER BY code", false))));
        menus.put("Target Management", () -> new CrudPanel("Target Simulasi", "lab_targets", "SELECT id, code, name, simulated_ip, os, security_level, status FROM lab_targets ORDER BY code",
            Field.text("code", "Target ID (mis. TGT-006)", true), Field.text("name", "Target Name", true), Field.text("simulated_ip", "Simulated IP (gunakan 192.0.2.x)", true), Field.text("os", "Operating System", false),
            Field.text("services", "Daftar layanan", false), Field.area("ports", "Port (format: 22/tcp/open/SSH;80/tcp/open/HTTP)", 3), Field.combo("security_level", "Tingkat keamanan", "Low", "Medium", "High"),
            Field.area("vuln_description", "Deskripsi kerentanan (untuk pembelajaran)", 3), Field.combo("status", "Status", "Active", "Inactive")));
        menus.put("Tool Management", () -> new CrudPanel("Tool", "tools", "SELECT id, code, name, tool_class, status FROM tools ORDER BY code",
            Field.text("code", "Tool Code", true), Field.text("name", "Tool Name", true), Field.area("description", "Description", 3),
            Field.combo("tool_class", "Implementasi (kelas Java)", "NetworkMapViewer", "PortInspector", "HttpRequestInspector", "PasswordStrengthAuditor", "HashDemonstrator", "SqlSecurityLab", "LogAnalyzer", "ReportBuilder"),
            Field.combo("status", "Status", "Active", "Inactive")));
        menus.put("Badge & Achievement", () -> new CrudPanel("Badge", "badges", "SELECT id, code, name, description, rule_type, rule_value FROM badges ORDER BY id",
            Field.text("code", "Badge Code", true), Field.text("name", "Badge Name", true), Field.text("description", "Description", false),
            Field.combo("rule_type", "Aturan (jenis)", "XP", "LABS", "MISSIONS", "LESSONS"), Field.number("rule_value", "Aturan (nilai minimal)")));
        menus.put("Reports & Activity", this::reports);
        menus.put("Announcements", () -> new CrudPanel("Announcement", "announcements",
            "SELECT a.id, a.title, u.username AS author, a.created_at FROM announcements a LEFT JOIN users u ON u.id=a.created_by ORDER BY a.id DESC",
            Field.text("title", "Judul", true), Field.area("message", "Isi pengumuman", 6).required(), Field.currentUser("created_by")));
    }

    private JComponent dashboard() {
        DatabaseManager db = DatabaseManager.get();
        JPanel p = new JPanel(new BorderLayout(0, 16)); p.setOpaque(false);
        JPanel head = new JPanel(); head.setOpaque(false); head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.add(Theme.title("Dashboard")); head.add(Theme.muted("Ringkasan platform dan aktivitas terbaru HACKLAB.")); head.add(Box.createVerticalStrut(14));
        JPanel grid = new JPanel(new GridLayout(2, 4, 14, 14)); grid.setOpaque(false);
        Object[][] st = {{"SELECT COUNT(*) FROM users WHERE role='PLAYER'", "Pemain", Theme.ACCENT}, {"SELECT COUNT(*) FROM learning_paths", "Learning Paths", Theme.GREEN},
            {"SELECT COUNT(*) FROM modules", "Modul", Theme.ACCENT}, {"SELECT COUNT(*) FROM lessons", "Lesson", Theme.GREEN},
            {"SELECT COUNT(*) FROM labs", "Lab", Theme.ACCENT}, {"SELECT COUNT(*) FROM missions", "Misi", Theme.GREEN},
            {"SELECT COALESCE(SUM(xp),0) FROM users WHERE role='PLAYER'", "Total XP seluruh pemain", Theme.WARN}, {"SELECT COUNT(*) FROM lab_attempts", "Percobaan lab/misi", Theme.ACCENT}};
        for (Object[] s : st) grid.add(Theme.statCard(String.format("%,d", db.count((String) s[0])), (String) s[1], (Color) s[2]));
        head.add(grid); head.add(Box.createVerticalStrut(16));
        p.add(head, BorderLayout.NORTH);
        p.add(new CrudPanel("Aktivitas Terbaru", "activity_logs",
            "SELECT a.id, COALESCE(u.username,'-') AS user, a.action, a.detail, a.created_at FROM activity_logs a LEFT JOIN users u ON u.id=a.user_id ORDER BY a.id DESC LIMIT 30").readOnly(), BorderLayout.CENTER);
        return p;
    }

    private JComponent reports() {
        CrudPanel board = new CrudPanel("Player Leaderboard", "users",
            "SELECT u.id, u.username, u.full_name, u.xp, (SELECT COUNT(*) FROM user_progress WHERE user_id=u.id AND item_type='LESSON') AS lessons, (SELECT COUNT(*) FROM user_progress WHERE user_id=u.id AND item_type='LAB') AS labs, (SELECT COUNT(*) FROM user_progress WHERE user_id=u.id AND item_type='MISSION') AS missions, (SELECT COUNT(*) FROM user_badges WHERE user_id=u.id) AS badges FROM users u WHERE u.role='PLAYER' ORDER BY u.xp DESC").readOnly();
        CrudPanel log = new CrudPanel("Activity Log", "activity_logs",
            "SELECT a.id, COALESCE(u.username,'-') AS user, a.action, a.detail, a.created_at FROM activity_logs a LEFT JOIN users u ON u.id=a.user_id ORDER BY a.id DESC LIMIT 500").readOnly();
        CrudPanel attempts = new CrudPanel("Riwayat Percobaan", "lab_attempts",
            "SELECT a.id, u.username, COALESCE(l.code,m.code) AS item, a.submitted_answer, IF(a.success=1,'BERHASIL','GAGAL') AS result, a.xp_earned, a.attempted_at FROM lab_attempts a JOIN users u ON u.id=a.user_id LEFT JOIN labs l ON l.id=a.lab_id LEFT JOIN missions m ON m.id=a.mission_id ORDER BY a.id DESC LIMIT 500").readOnly();
        JPanel export = new JPanel(new BorderLayout(0, 12)); export.setOpaque(false);
        JTextArea ta = Theme.area(14); ta.setEditable(false); ta.setFont(Theme.MONO); ta.setText(ReportManager.systemReport());
        Theme.HButton save = Theme.primary("Simpan Laporan Sistem (.txt)");
        save.addActionListener(e -> {
            JFileChooser fc = new JFileChooser(); fc.setSelectedFile(new File("hacklab-system-report.txt"));
            if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try { ReportManager.save(ta.getText(), fc.getSelectedFile()); Theme.success(this, "Tersimpan", "Laporan disimpan ke:\n" + fc.getSelectedFile()); } catch (IOException ex) { Theme.error(this, "Gagal", ex.getMessage()); }
            }
        });
        export.add(Theme.h2("Ringkasan Sistem"), BorderLayout.NORTH); export.add(Theme.scroll(ta), BorderLayout.CENTER); export.add(save, BorderLayout.SOUTH);
        JPanel exp = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)); exp.setOpaque(false);
        save.setAlignmentX(0f);
        return tabs(new String[]{"Leaderboard", "Activity Log", "Riwayat Percobaan", "Ringkasan & Ekspor"}, board, log, attempts, export);
    }
}
