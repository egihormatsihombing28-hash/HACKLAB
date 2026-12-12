package hacklab.tools;

import hacklab.core.PasswordUtil;
import hacklab.ui.Theme;
import javax.swing.*;
import java.awt.*;
import java.nio.charset.StandardCharsets;
import java.security.*;

/** Memperlihatkan perbedaan hash cepat (MD5/SHA) dengan password hashing ber-salt (PBKDF2). */
public class HashDemonstrator extends Tool {
    public HashDemonstrator() { super("Hash Demonstrator", "Bandingkan MD5, SHA-1, SHA-256, dan PBKDF2 ber-salt untuk memahami cara menyimpan password."); }

    @Override public JPanel createPanel() {
        JTextField in = Theme.field(); in.setText("hacklab");
        JTextArea out = output();
        Theme.HButton plain = Theme.primary("Hitung MD5 / SHA"), pb = Theme.button("PBKDF2 + salt acak");
        plain.addActionListener(e -> {
            String s = in.getText(), s2 = s + ".";
            out.setText("Input      : " + s + "\n\nMD5        : " + hex("MD5", s) + "\nSHA-1      : " + hex("SHA-1", s) + "\nSHA-256    : " + hex("SHA-256", s)
                + "\n\nAvalanche effect (input + \".\"):\nSHA-256    : " + hex("SHA-256", s2)
                + "\n\nCatatan: input yang sama SELALU menghasilkan hash yang sama. Hash cepat seperti MD5/SHA-256 polos mudah ditebak massal\n"
                + "sehingga TIDAK cocok untuk menyimpan password.");
        });
        pb.addActionListener(e -> {
            StringBuilder sb = new StringBuilder("Input: " + in.getText() + "\n\nPBKDF2-HMAC-SHA256, 10.000 iterasi, salt acak tiap kali:\n\n");
            for (int i = 1; i <= 2; i++) {
                byte[] salt = new byte[8]; new SecureRandom().nextBytes(salt);
                sb.append("Percobaan ").append(i).append("\n  salt : ").append(hex(salt)).append("\n  hash : ").append(hex(PasswordUtil.pbkdf2(in.getText().toCharArray(), salt, 10_000))).append("\n\n");
            }
            sb.append("Input sama, hasil berbeda karena salt berbeda. Inilah sebabnya dua pengguna dengan password sama\ntidak memiliki hash yang sama, dan tabel hash siap pakai (rainbow table) menjadi tidak efektif.");
            out.setText(sb.toString());
        });
        JPanel btn = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); btn.setOpaque(false); btn.add(plain); btn.add(pb);
        JPanel top = new JPanel(new BorderLayout(0, 10)); top.setOpaque(false); top.add(in, BorderLayout.NORTH); top.add(btn, BorderLayout.SOUTH);
        JPanel body = new JPanel(new BorderLayout(0, 12)); body.setOpaque(false); body.add(top, BorderLayout.NORTH); body.add(Theme.scroll(out), BorderLayout.CENTER);
        return frame(body);
    }

    private static String hex(String alg, String s) {
        try { return hex(MessageDigest.getInstance(alg).digest(s.getBytes(StandardCharsets.UTF_8))); } catch (NoSuchAlgorithmException e) { return "n/a"; }
    }
    private static String hex(byte[] b) { StringBuilder sb = new StringBuilder(); for (byte x : b) sb.append(String.format("%02x", x)); return sb.toString(); }
}
