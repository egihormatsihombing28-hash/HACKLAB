package hacklab.tools;

import hacklab.ui.Theme;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Abstraction: kontrak semua tools simulasi. Polymorphism: tiap subclass membangun panel berbeda. */
public abstract class Tool {
    private final String name, description;

    protected Tool(String name, String description) { this.name = name; this.description = description; }
    public String getName() { return name; }
    public String getDescription() { return description; }

    /** Setiap tool membuat antarmuka simulasinya sendiri. */
    public abstract JPanel createPanel();

    /** Bingkai seragam: judul + deskripsi + badan tool. */
    protected JPanel frame(JComponent body) {
        JPanel p = new JPanel(new BorderLayout(0, 12)); p.setBackground(Theme.BG); p.setBorder(new EmptyBorder(14, 16, 16, 16));
        JPanel head = new JPanel(); head.setOpaque(false); head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.add(Theme.label(name, Theme.BASE.deriveFont(Font.BOLD, 20f), Theme.ACCENT));
        head.add(Box.createVerticalStrut(2)); head.add(Theme.muted(description));
        JLabel note = Theme.label("SIMULASI - seluruh data berasal dari lingkungan HACKLAB, tidak ada koneksi ke sistem nyata.", Theme.BASE.deriveFont(11f), Theme.WARN);
        head.add(Box.createVerticalStrut(2)); head.add(note);
        p.add(head, BorderLayout.NORTH); p.add(body, BorderLayout.CENTER);
        return p;
    }

    protected static JTextArea output() { JTextArea a = Theme.area(8); a.setEditable(false); a.setFont(Theme.MONO); return a; }
}
