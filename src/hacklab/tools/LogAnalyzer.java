package hacklab.tools;

import hacklab.ui.Theme;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.*;
import java.util.regex.*;

/** Menganalisis log autentikasi bergaya sshd: hitung login gagal per IP dan tandai pola mencurigakan. */
public class LogAnalyzer extends Tool {
    private static final Pattern FAIL = Pattern.compile("Failed password for (?:invalid user )?(\\S+) from (\\d+\\.\\d+\\.\\d+\\.\\d+)");
    private static final Pattern OK = Pattern.compile("Accepted password for (\\S+) from (\\d+\\.\\d+\\.\\d+\\.\\d+)");

    public LogAnalyzer() { super("Log Analyzer", "Analisis log autentikasi simulasi untuk menemukan pola login gagal yang mencurigakan."); }

    static String sampleLog() {
        StringBuilder sb = new StringBuilder();
        String[] users = {"admin", "root", "test", "oracle"};
        int s = 0;
        sb.append(line(2, s++, "Accepted password for budi from 192.0.2.40"));
        for (int i = 0; i < 14; i++) sb.append(line(14, s++, "Failed password for " + (i % 3 == 0 ? "invalid user " : "") + users[i % 4] + " from 198.51.100.77 port " + (40000 + i * 7) + " ssh2"));
        sb.append(line(14, s++, "Accepted password for admin from 198.51.100.77 port 40111 ssh2"));
        for (int i = 0; i < 3; i++) sb.append(line(20, s++, "Failed password for dina from 203.0.113.15 port " + (51000 + i) + " ssh2"));
        sb.append(line(21, s++, "Accepted password for dina from 203.0.113.15 port 51004 ssh2"));
        sb.append(line(30, s, "Failed password for budi from 192.0.2.40 port 52100 ssh2"));
        return sb.toString();
    }
    private static String line(int min, int sec, String msg) { return String.format("Nov 14 02:%02d:%02d lab-linux-server sshd[1204]: %s%n", min, sec % 60, msg); }

    @Override public JPanel createPanel() {
        JTextArea in = Theme.area(12); in.setFont(Theme.MONO); in.setLineWrap(false); in.setText(sampleLog());
        JTextArea summary = output();
        DefaultTableModel model = new DefaultTableModel(new String[]{"Source IP", "Failed", "Users targeted", "Login success after failures", "Status"}, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        JTable table = new JTable(model); Theme.table(table);
        Theme.HButton go = Theme.primary("Analyze"), reset = Theme.button("Reset log contoh");
        reset.addActionListener(e -> in.setText(sampleLog()));
        go.addActionListener(e -> {
            Map<String, Integer> fails = new LinkedHashMap<>(); Map<String, Set<String>> targeted = new HashMap<>(); Map<String, Boolean> ok = new HashMap<>();
            for (String l : in.getText().split("\n")) {
                Matcher m = FAIL.matcher(l);
                if (m.find()) { fails.merge(m.group(2), 1, Integer::sum); targeted.computeIfAbsent(m.group(2), k -> new TreeSet<>()).add(m.group(1)); continue; }
                m = OK.matcher(l); if (m.find()) ok.put(m.group(2), true);
            }
            java.util.List<Map.Entry<String, Integer>> sorted = new ArrayList<>(fails.entrySet()); sorted.sort((a, b) -> b.getValue() - a.getValue());
            model.setRowCount(0); StringBuilder sb = new StringBuilder(); int total = 0;
            for (Map.Entry<String, Integer> e2 : sorted) {
                String ip = e2.getKey(); int n = e2.getValue(); total += n; boolean succ = ok.containsKey(ip);
                String st = n >= 10 && succ ? "CRITICAL - kemungkinan akun berhasil dibobol" : n >= 5 ? "SUSPICIOUS - pola brute force" : "Normal";
                model.addRow(new Object[]{ip, n, String.join(", ", targeted.get(ip)), succ ? "YA" : "tidak", st});
            }
            sb.append("Total login gagal: ").append(total).append("   |   IP berbeda: ").append(fails.size()).append("\n");
            if (!sorted.isEmpty()) sb.append("IP dengan kegagalan terbanyak: ").append(sorted.get(0).getKey()).append(" (").append(sorted.get(0).getValue()).append("x)\n\n");
            sb.append("Rekomendasi penanganan:\n - Blokir/batasi IP sumber pada firewall.\n - Reset password akun yang berhasil login setelah banyak kegagalan.\n - Aktifkan account lockout, rate limiting, dan MFA.\n - Tinjau akun yang ditarget (admin/root) dan nonaktifkan login root via SSH.");
            summary.setText(sb.toString()); summary.setCaretPosition(0);
        });
        JPanel btn = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); btn.setOpaque(false); btn.add(go); btn.add(reset);
        JPanel left = new JPanel(new BorderLayout(0, 8)); left.setOpaque(false); left.add(Theme.scroll(in), BorderLayout.CENTER); left.add(btn, BorderLayout.SOUTH);
        JPanel right = new JPanel(new BorderLayout(0, 8)); right.setOpaque(false); right.add(Theme.scroll(table), BorderLayout.CENTER);
        JScrollPane ss = Theme.scroll(summary); ss.setPreferredSize(new Dimension(100, 170)); right.add(ss, BorderLayout.SOUTH);
        JSplitPane sp = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right); sp.setResizeWeight(0.45); sp.setBorder(null); sp.setBackground(Theme.BG);
        return frame(sp);
    }
}
