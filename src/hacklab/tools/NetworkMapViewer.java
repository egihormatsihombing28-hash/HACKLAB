package hacklab.tools;

import hacklab.core.DatabaseManager;
import hacklab.ui.Theme;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.Map;

/** Menggambar topologi star dari target simulasi (data tabel lab_targets). */
public class NetworkMapViewer extends Tool {
    public NetworkMapViewer() { super("Network Map Viewer", "Peta perangkat jaringan simulasi. Klik sebuah perangkat untuk melihat detailnya."); }

    @Override public JPanel createPanel() {
        List<Map<String, Object>> targets = DatabaseManager.get().rows("SELECT * FROM lab_targets WHERE status='Active' ORDER BY code");
        JTextArea info = output(); info.setText("Klik sebuah perangkat pada peta untuk melihat OS, IP, layanan, dan catatan keamanannya.");
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new Canvas(targets, info), Theme.scroll(info));
        split.setResizeWeight(1); split.setDividerLocation(560); split.setBorder(null); split.setBackground(Theme.BG);
        return frame(split);
    }

    static String role(String name) {
        String n = name.toUpperCase();
        return n.contains("DNS") ? "DNS Server" : n.contains("DB") ? "Database Server" : n.contains("WEB") ? "Web Server" : n.contains("LINUX") ? "Linux Server" : n.contains("CLIENT") ? "Client PC" : "Host";
    }

    private static class Canvas extends JPanel {
        private final List<Map<String, Object>> t; private final JTextArea info; private int selected = -1;
        Canvas(List<Map<String, Object>> t, JTextArea info) {
            this.t = t; this.info = info; setBackground(Theme.CARD); setPreferredSize(new Dimension(560, 420));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    for (int i = 0; i < t.size(); i++) if (rect(i).contains(e.getPoint())) { selected = i; show(i); repaint(); return; }
                }
            });
        }
        private Rectangle rect(int i) {
            int cols = Math.max(1, (getWidth() - 20) / 160), r = i / cols, inRow = Math.min(cols, t.size() - r * cols);
            return new Rectangle((getWidth() - inRow * 160) / 2 + (i % cols) * 160 + 10, 250 + r * 100, 140, 66);
        }
        private void show(int i) {
            Map<String, Object> m = t.get(i);
            info.setText(m.get("name") + "  [" + role((String) m.get("name")) + "]\n\nIP simulasi : " + m.get("simulated_ip") + "\nOS          : " + m.get("os")
                + "\nLayanan     : " + m.get("services") + "\nKeamanan    : " + m.get("security_level") + "\n\nCatatan:\n" + m.get("vuln_description"));
            info.setCaretPosition(0);
        }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create(); g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0x1A2542)); for (int x = 0; x < getWidth(); x += 30) g2.drawLine(x, 0, x, getHeight()); for (int y = 0; y < getHeight(); y += 30) g2.drawLine(0, y, getWidth(), y);
            int cx = getWidth() / 2;
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(Theme.LINE); g2.drawLine(cx, 62, cx, 128);
            for (int i = 0; i < t.size(); i++) { Rectangle r = rect(i); g2.setColor(i == selected ? Theme.ACCENT : Theme.LINE); g2.drawLine(cx, 168, r.x + r.width / 2, r.y); }
            node(g2, cx - 70, 16, 140, 46, "INTERNET", "Public network", Theme.MUTED, false);
            node(g2, cx - 80, 128, 160, 46, "ROUTER / FIREWALL", "192.0.2.1 (gateway)", Theme.ACCENT, false);
            for (int i = 0; i < t.size(); i++) {
                Map<String, Object> m = t.get(i); String lvl = (String) m.get("security_level");
                Color c = lvl.equals("High") ? Theme.GREEN : lvl.equals("Medium") ? Theme.WARN : Theme.DANGER;
                Rectangle r = rect(i); node(g2, r.x, r.y, r.width, r.height, (String) m.get("name"), (String) m.get("simulated_ip"), c, i == selected);
            }
            g2.setColor(Theme.MUTED); g2.setFont(Theme.BASE.deriveFont(11f));
            g2.drawString("Warna garis tepi = tingkat keamanan:  hijau High  |  kuning Medium  |  merah Low", 14, getHeight() - 12);
            g2.dispose();
        }
        private void node(Graphics2D g2, int x, int y, int w, int h, String a, String b, Color c, boolean sel) {
            g2.setColor(sel ? Theme.CARD2 : Theme.BG); g2.fillRoundRect(x, y, w, h, 14, 14);
            g2.setColor(c); g2.setStroke(new BasicStroke(sel ? 3f : 1.6f)); g2.drawRoundRect(x, y, w, h, 14, 14);
            g2.setColor(Theme.TEXT); g2.setFont(Theme.BASE.deriveFont(Font.BOLD, 11.5f)); g2.drawString(a, x + 10, y + h / 2 - 3);
            g2.setColor(Theme.MUTED); g2.setFont(Theme.BASE.deriveFont(11f)); g2.drawString(b, x + 10, y + h / 2 + 14);
        }
    }
}
