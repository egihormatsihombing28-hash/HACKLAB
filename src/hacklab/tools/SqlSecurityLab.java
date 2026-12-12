package hacklab.tools;

import hacklab.ui.Theme;
import javax.swing.*;
import java.awt.*;

/** Simulasi teks murni: membandingkan penyambungan string (rentan) dengan prepared statement. Tidak ada koneksi database. */
public class SqlSecurityLab extends Tool {
    public SqlSecurityLab() { super("SQL Security Lab", "Pelajari mengapa penyambungan string pada query berbahaya dan bagaimana prepared statement mencegahnya."); }

    @Override public JPanel createPanel() {
        JTextField user = Theme.field(), pass = Theme.field();
        user.setText("budi"); pass.setText("rahasia123");
        JTextArea out = output();
        Theme.HButton run = Theme.primary("Bandingkan"), sample = Theme.button("Isi contoh input bermasalah");
        sample.addActionListener(e -> { user.setText("' OR '1'='1' -- "); pass.setText("apa-saja"); });
        run.addActionListener(e -> {
            String u = user.getText(), p = pass.getText();
            String vulnerable = "SELECT * FROM users WHERE username='" + u + "' AND password='" + p + "'";
            String l = vulnerable.toLowerCase();
            boolean breaks = u.contains("'") || p.contains("'");
            boolean bypass = breaks && (l.contains(" or ") || l.contains("--") || l.contains("#"));
            StringBuilder sb = new StringBuilder();
            sb.append("[A] KODE RENTAN (string concatenation)\n  query = \"SELECT * FROM users WHERE username='\" + user + \"' AND password='\" + pass + \"'\"\n\n  Query yang terbentuk:\n  ").append(vulnerable).append("\n\n");
            if (bypass) sb.append("  HASIL SIMULASI: tanda kutip pada input memutus string literal sehingga STRUKTUR query berubah.\n  Kondisi dapat selalu bernilai benar / sisa query diabaikan -> pemeriksaan password terlewati.\n");
            else if (breaks) sb.append("  HASIL SIMULASI: input mengandung tanda kutip. Query bisa error atau berperilaku tak terduga.\n");
            else sb.append("  HASIL SIMULASI: input normal, query berjalan seperti yang diharapkan.\n");
            sb.append("\n[B] KODE AMAN (PreparedStatement)\n  PreparedStatement ps = conn.prepareStatement(\"SELECT * FROM users WHERE username = ? AND password_hash = ?\");\n  ps.setString(1, user);\n  ps.setString(2, hash(pass));\n\n  Parameter diperlakukan sebagai DATA, bukan perintah SQL:\n  ?1 = '").append(u.replace("'", "\\'")).append("'\n  ?2 = hash dari password\n");
            sb.append("  HASIL SIMULASI: input aneh hanya dicari sebagai nama pengguna dan tidak menemukan baris -> login ditolak.\n");
            sb.append("\nPencegahan: prepared statement, validasi input, hak akses database minimal, pesan error generik, password disimpan sebagai hash ber-salt.");
            out.setText(sb.toString()); out.setCaretPosition(0);
        });
        JPanel form = new JPanel(new GridLayout(2, 2, 10, 6)); form.setOpaque(false);
        form.add(Theme.muted("Username (input pengguna)")); form.add(Theme.muted("Password (input pengguna)")); form.add(user); form.add(pass);
        JPanel btn = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); btn.setOpaque(false); btn.add(run); btn.add(sample);
        JPanel top = new JPanel(new BorderLayout(0, 10)); top.setOpaque(false); top.add(form, BorderLayout.NORTH); top.add(btn, BorderLayout.SOUTH);
        JPanel body = new JPanel(new BorderLayout(0, 12)); body.setOpaque(false); body.add(top, BorderLayout.NORTH); body.add(Theme.scroll(out), BorderLayout.CENTER);
        return frame(body);
    }
}
