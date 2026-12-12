package hacklab.tools;

import hacklab.ui.Theme;
import javax.swing.*;
import java.awt.*;
import java.util.*;

/** Memecah HTTP request mentah menjadi method, path, parameter, header, dan body; plus kamus status code. */
public class HttpRequestInspector extends Tool {
    private static final String SAMPLE = "POST /login.php?lang=id HTTP/1.1\nHost: shop.example.test\nUser-Agent: HackLabBrowser/1.0\nContent-Type: application/x-www-form-urlencoded\nCookie: PHPSESSID=abc123xyz\nContent-Length: 29\n\nusername=budi&password=rahasia";
    private static final Map<Integer, String> CODES = new LinkedHashMap<>();
    static {
        CODES.put(200, "OK - permintaan berhasil."); CODES.put(301, "Moved Permanently - sumber daya pindah permanen."); CODES.put(302, "Found - pengalihan sementara.");
        CODES.put(400, "Bad Request - permintaan tidak valid."); CODES.put(401, "Unauthorized - butuh autentikasi."); CODES.put(403, "Forbidden - terautentikasi tetapi tidak berhak (access control).");
        CODES.put(404, "Not Found - sumber daya tidak ada."); CODES.put(500, "Internal Server Error - kesalahan di sisi server.");
    }

    public HttpRequestInspector() { super("HTTP Request Inspector", "Pelajari struktur HTTP request/response dan arti status code."); }

    @Override public JPanel createPanel() {
        JTextArea in = Theme.area(10); in.setFont(Theme.MONO); in.setText(SAMPLE);
        JTextArea out = output();
        Theme.HButton parse = Theme.primary("Analisis Request");
        parse.addActionListener(e -> out.setText(analyze(in.getText())));
        JComboBox<String> codes = Theme.combo(new JComboBox<>());
        for (Map.Entry<Integer, String> c : CODES.entrySet()) codes.addItem(c.getKey() + " - " + c.getValue());
        JPanel bottom = new JPanel(new BorderLayout(0, 6)); bottom.setOpaque(false); bottom.add(Theme.muted("Kamus status code:"), BorderLayout.NORTH); bottom.add(codes, BorderLayout.CENTER);
        JPanel left = new JPanel(new BorderLayout(0, 8)); left.setOpaque(false); left.add(Theme.scroll(in), BorderLayout.CENTER); left.add(parse, BorderLayout.SOUTH);
        JSplitPane sp = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, Theme.scroll(out)); sp.setResizeWeight(0.5); sp.setBorder(null); sp.setBackground(Theme.BG);
        JPanel body = new JPanel(new BorderLayout(0, 10)); body.setOpaque(false); body.add(sp, BorderLayout.CENTER); body.add(bottom, BorderLayout.SOUTH);
        return frame(body);
    }

    static String analyze(String raw) {
        String[] parts = raw.replace("\r", "").split("\n\n", 2);
        String[] lines = parts[0].split("\n");
        String[] rl = lines[0].trim().split(" ");
        if (rl.length < 3) return "Request line tidak valid. Format: METHOD /path HTTP/1.1";
        StringBuilder sb = new StringBuilder("REQUEST LINE\n  Method  : " + rl[0] + methodNote(rl[0]) + "\n");
        String path = rl[1], query = "";
        int q = path.indexOf('?'); if (q >= 0) { query = path.substring(q + 1); path = path.substring(0, q); }
        sb.append("  Path    : ").append(path).append("\n  Version : ").append(rl[2]).append("\n");
        if (!query.isEmpty()) { sb.append("\nQUERY PARAMETERS\n"); for (String kv : query.split("&")) sb.append("  ").append(kv.replace("=", "  =  ")).append("\n"); }
        sb.append("\nHEADERS\n");
        for (int i = 1; i < lines.length; i++) {
            sb.append("  ").append(lines[i]).append("\n");
            if (lines[i].toLowerCase().startsWith("cookie:")) sb.append("    ^ Cookie sesi: harus Secure + HttpOnly + SameSite.\n");
        }
        if (parts.length > 1 && !parts[1].trim().isEmpty()) {
            sb.append("\nBODY\n");
            for (String kv : parts[1].trim().split("&")) sb.append("  ").append(kv.replace("=", "  =  ")).append("\n");
            sb.append("  ^ Data sensitif harus dikirim lewat HTTPS, bukan di URL.\n");
        }
        return sb.toString();
    }
    private static String methodNote(String m) {
        switch (m.toUpperCase()) { case "GET": return "  (membaca data)"; case "POST": return "  (mengirim data baru)"; case "PUT": return "  (mengganti data)"; case "DELETE": return "  (menghapus data)"; default: return ""; }
    }
}
