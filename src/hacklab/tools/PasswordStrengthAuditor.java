package hacklab.tools;

import hacklab.ui.Theme;
import javax.swing.*;
import javax.swing.event.*;
import java.awt.*;
import java.util.*;

/** Menilai kekuatan password contoh: entropi, pola lemah, estimasi waktu tebak. Password tidak disimpan. */
public class PasswordStrengthAuditor extends Tool {
    private static final Set<String> COMMON = new HashSet<>(Arrays.asList("123456", "password", "qwerty", "admin", "admin123", "letmein", "iloveyou",
            "p@ssw0rd", "password1", "welcome", "abc123", "12345678", "111111", "qwerty123", "root", "dragon", "monkey"));

    public PasswordStrengthAuditor() { super("Password Strength Auditor", "Menilai kekuatan password contoh berdasarkan panjang, variasi karakter, pola, dan entropi."); }

    @Override public JPanel createPanel() {
        JPasswordField pw = Theme.field(new JPasswordField()); pw.setEchoChar((char) 0);
        JCheckBox show = new JCheckBox("Tampilkan", true); show.setOpaque(false); show.setForeground(Theme.MUTED);
        show.addActionListener(e -> pw.setEchoChar(show.isSelected() ? (char) 0 : '*'));
        JLabel verdict = Theme.label("Ketik password contoh...", Theme.BASE.deriveFont(Font.BOLD, 20f), Theme.MUTED);
        Theme.Bar bar = new Theme.Bar(0, Theme.ACCENT);
        JTextArea out = output();
        DocumentListener dl = new DocumentListener() {
            void upd() {
                String p = new String(pw.getPassword());
                if (p.isEmpty()) { verdict.setText("Ketik password contoh..."); verdict.setForeground(Theme.MUTED); bar.setValue(0); out.setText(""); return; }
                double e = entropy(p); int score = (int) Math.min(100, e / 80.0 * 100);
                String v; Color c;
                if (e < 28) { v = "Sangat Lemah"; c = Theme.DANGER; } else if (e < 40) { v = "Lemah"; c = Theme.DANGER; }
                else if (e < 60) { v = "Cukup"; c = Theme.WARN; } else if (e < 80) { v = "Kuat"; c = Theme.GREEN; } else { v = "Sangat Kuat"; c = Theme.GREEN; }
                verdict.setText(v + "  -  skor " + score + "/100"); verdict.setForeground(c); bar.setValue(score);
                StringBuilder sb = new StringBuilder();
                sb.append(String.format("Panjang            : %d karakter%n", p.length()));
                sb.append(String.format("Huruf kecil/besar  : %s / %s%n", p.matches(".*[a-z].*") ? "ya" : "tidak", p.matches(".*[A-Z].*") ? "ya" : "tidak"));
                sb.append(String.format("Angka / simbol     : %s / %s%n", p.matches(".*\\d.*") ? "ya" : "tidak", p.matches(".*[^A-Za-z0-9].*") ? "ya" : "tidak"));
                sb.append(String.format("Entropi efektif    : %.1f bit%n", e));
                sb.append(String.format("Estimasi waktu tebak (10 miliar tebakan/detik, hash cepat): %s%n%n", human(Math.pow(2, e) / 2 / 1e10)));
                sb.append("Temuan & rekomendasi:\n");
                if (COMMON.contains(p.toLowerCase())) sb.append(" - Password ada di daftar password umum. Jangan dipakai.\n");
                if (p.matches(".*(.)\\1\\1.*")) sb.append(" - Ada karakter berulang 3x atau lebih.\n");
                if (hasSequence(p)) sb.append(" - Ada urutan mudah ditebak (abc, 123, qwerty).\n");
                if (p.length() < 12) sb.append(" - Perpanjang minimal 12-16 karakter; passphrase 4+ kata acak sangat efektif.\n");
                if (!p.matches(".*[^A-Za-z0-9].*") && p.length() < 16) sb.append(" - Tambahkan variasi karakter atau panjang.\n");
                sb.append(" - Gunakan password unik per akun, password manager, dan aktifkan MFA.\n");
                out.setText(sb.toString()); out.setCaretPosition(0);
            }
            public void insertUpdate(DocumentEvent e) { upd(); } public void removeUpdate(DocumentEvent e) { upd(); } public void changedUpdate(DocumentEvent e) { upd(); }
        };
        pw.getDocument().addDocumentListener(dl);
        JPanel top = new JPanel(new BorderLayout(10, 0)); top.setOpaque(false); top.add(pw, BorderLayout.CENTER); top.add(show, BorderLayout.EAST);
        JPanel mid = new JPanel(new BorderLayout(0, 8)); mid.setOpaque(false); mid.add(verdict, BorderLayout.NORTH); mid.add(bar, BorderLayout.CENTER);
        JPanel north = new JPanel(new BorderLayout(0, 12)); north.setOpaque(false); north.add(top, BorderLayout.NORTH); north.add(mid, BorderLayout.CENTER);
        JPanel body = new JPanel(new BorderLayout(0, 12)); body.setOpaque(false); body.add(north, BorderLayout.NORTH); body.add(Theme.scroll(out), BorderLayout.CENTER);
        return frame(body);
    }

    static double entropy(String p) {
        int pool = (p.matches(".*[a-z].*") ? 26 : 0) + (p.matches(".*[A-Z].*") ? 26 : 0) + (p.matches(".*\\d.*") ? 10 : 0) + (p.matches(".*[^A-Za-z0-9].*") ? 33 : 0);
        double e = p.length() * Math.log(Math.max(pool, 1)) / Math.log(2);
        if (COMMON.contains(p.toLowerCase())) e = Math.min(e, 10);
        if (p.matches(".*(.)\\1\\1.*")) e -= 8;
        if (hasSequence(p)) e -= 10;
        return Math.max(0, e);
    }
    static boolean hasSequence(String p) {
        String l = p.toLowerCase();
        for (String s : new String[]{"abc", "bcd", "cde", "123", "234", "345", "456", "567", "678", "789", "qwe", "wer", "asd", "zxc"}) if (l.contains(s)) return true;
        return false;
    }
    static String human(double s) {
        if (s < 1) return "kurang dari 1 detik"; if (s < 60) return String.format("%.0f detik", s); if (s < 3600) return String.format("%.0f menit", s / 60);
        if (s < 86400) return String.format("%.0f jam", s / 3600); if (s < 31557600) return String.format("%.0f hari", s / 86400);
        double y = s / 31557600; if (y < 1e6) return String.format("%,.0f tahun", y); return "lebih dari satu juta tahun";
    }
}
