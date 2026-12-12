package hacklab.ui;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.*;
import javax.swing.table.*;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.*;

/** Tema gelap bergaya "cyber" + komponen bergaya kustom yang dipakai seluruh aplikasi. */
public final class Theme {
    public static final Color BG = new Color(0x0B1020), SIDEBAR = new Color(0x0E1528), CARD = new Color(0x141E36),
            CARD2 = new Color(0x1B2745), LINE = new Color(0x25324F), ACCENT = new Color(0x22D3EE), GREEN = new Color(0x34D399),
            WARN = new Color(0xFBBF24), DANGER = new Color(0xF87171), TEXT = new Color(0xE5E7EB), MUTED = new Color(0x94A3B8);
    public static final Font BASE = new Font("SansSerif", Font.PLAIN, 13), BOLD = BASE.deriveFont(Font.BOLD),
            MONO = new Font("Monospaced", Font.PLAIN, 13);

    private Theme() {}

    public static void install() {
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) { }
        for (String k : new String[]{"Panel.background", "OptionPane.background", "TabbedPane.background", "SplitPane.background"}) UIManager.put(k, BG);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("ToolTip.background", CARD2);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("Label.font", BASE);
        UIManager.put("TextField.font", BASE);
        UIManager.put("Table.font", BASE);
        UIManager.put("Tree.font", BASE);
        UIManager.put("List.font", BASE);
    }

    // ---------- label helpers ----------
    public static JLabel label(String t, Font f, Color c) { JLabel l = new JLabel(t); l.setFont(f); l.setForeground(c); return l; }
    public static JLabel title(String t) { return label(t, BASE.deriveFont(Font.BOLD, 24f), TEXT); }
    public static JLabel h2(String t) { return label(t, BASE.deriveFont(Font.BOLD, 16f), TEXT); }
    public static JLabel muted(String t) { return label(t, BASE, MUTED); }
    public static String esc(String s) { return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    // ---------- containers ----------
    public static class Card extends JPanel {
        private final Color fill; private final int arc;
        public Card() { this(CARD, 18); }
        public Card(Color fill, int arc) { this.fill = fill; this.arc = arc; setOpaque(false); setBorder(new EmptyBorder(16, 18, 16, 18)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill); g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.setColor(LINE); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose(); super.paintComponent(g);
        }
    }

    public static JPanel page() { JPanel p = new JPanel(new BorderLayout(0, 14)); p.setBackground(BG); p.setBorder(new EmptyBorder(22, 26, 22, 26)); return p; }

    /** Kartu statistik: angka besar + keterangan. */
    public static JComponent statCard(String value, String caption, Color accent) {
        Card c = new Card(); c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        JLabel v = label(value, BASE.deriveFont(Font.BOLD, 28f), accent);
        c.add(v); c.add(muted(caption));
        return c;
    }

    // ---------- buttons ----------
    public static class HButton extends JButton {
        private final boolean primary; private boolean hover; private Color tint;
        public HButton(String t, boolean primary) {
            super(t); this.primary = primary;
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false);
            setFont(BOLD); setForeground(primary ? BG : TEXT); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 18, 9, 18));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        public HButton tint(Color c) { tint = c; return this; }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color base = tint != null ? tint : primary ? ACCENT : CARD2;
            Color c = !isEnabled() ? LINE : hover ? (primary || tint != null ? base.brighter() : LINE) : base;
            g2.setColor(c); g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            if (!primary && tint == null) { g2.setColor(LINE); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12); }
            g2.dispose();
            setForeground(!isEnabled() ? MUTED : (primary || tint != null) ? BG : TEXT);
            super.paintComponent(g);
        }
    }
    public static HButton button(String t) { return new HButton(t, false); }
    public static HButton primary(String t) { return new HButton(t, true); }

    /** Tombol navigasi sidebar dengan penanda aktif. */
    public static class NavButton extends JButton {
        private boolean active, hover;
        public NavButton(String t) {
            super(t); setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false);
            setHorizontalAlignment(SwingConstants.LEFT); setFont(BASE.deriveFont(14f)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(11, 22, 11, 14)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            });
        }
        public void setActive(boolean a) { active = a; repaint(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            if (active || hover) { g2.setColor(active ? CARD2 : new Color(0x121C34)); g2.fillRect(0, 0, getWidth(), getHeight()); }
            if (active) { g2.setColor(ACCENT); g2.fillRect(0, 0, 4, getHeight()); }
            g2.dispose();
            setForeground(active ? ACCENT : hover ? TEXT : MUTED);
            super.paintComponent(g);
        }
    }

    /** Progress bar membulat. */
    public static class Bar extends JComponent {
        private int value; private Color color;
        public Bar(int value, Color color) { this.value = value; this.color = color; setPreferredSize(new Dimension(200, 12)); setMinimumSize(new Dimension(40, 12)); }
        public void setValue(int v) { value = Math.max(0, Math.min(100, v)); repaint(); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = getHeight(), w = getWidth();
            g2.setColor(LINE); g2.fillRoundRect(0, 0, w, h, h, h);
            if (value > 0) { g2.setPaint(new GradientPaint(0, 0, color.darker(), w, 0, color)); g2.fillRoundRect(0, 0, Math.max(h, w * value / 100), h, h, h); }
            g2.dispose();
        }
    }

    // ---------- inputs ----------
    public static <T extends JTextComponent> T field(T f) {
        f.setBackground(CARD2); f.setForeground(TEXT); f.setCaretColor(ACCENT); f.setFont(f instanceof JTextArea ? BASE : BASE.deriveFont(14f));
        f.setSelectionColor(new Color(0x155E75)); f.setSelectedTextColor(Color.WHITE);
        f.setBorder(new CompoundBorder(new LineBorder(LINE, 1, true), new EmptyBorder(7, 10, 7, 10)));
        return f;
    }
    public static JTextField field() { return field(new JTextField()); }
    public static JTextArea area(int rows) { JTextArea a = field(new JTextArea(rows, 30)); a.setLineWrap(true); a.setWrapStyleWord(true); return a; }

    public static <T> JComboBox<T> combo(JComboBox<T> c) {
        c.setBackground(CARD2); c.setForeground(TEXT); c.setFont(BASE.deriveFont(14f));
        c.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() { return new BasicArrowButton(SwingConstants.SOUTH, CARD2, LINE, ACCENT, CARD2); }
        });
        c.setBorder(new LineBorder(LINE, 1, true));
        c.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean f) {
                JLabel x = (JLabel) super.getListCellRendererComponent(l, v, i, sel, f);
                x.setBackground(sel ? new Color(0x155E75) : CARD2); x.setForeground(TEXT); x.setBorder(new EmptyBorder(5, 8, 5, 8)); return x;
            }
        });
        return c;
    }

    /** Pasangan id + label untuk combo box (relasi foreign key). */
    public static final class Item {
        public final int id; public final String label;
        public Item(int id, String label) { this.id = id; this.label = label; }
        @Override public String toString() { return label; }
    }

    // ---------- table / scroll ----------
    public static void table(JTable t) {
        t.setBackground(CARD); t.setForeground(TEXT); t.setGridColor(LINE); t.setRowHeight(30); t.setFont(BASE);
        t.setSelectionBackground(new Color(0x164E63)); t.setSelectionForeground(Color.WHITE);
        t.setShowVerticalLines(false); t.setFillsViewportHeight(true); t.setIntercellSpacing(new Dimension(0, 1));
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, s, false, r, c);
                l.setBorder(new EmptyBorder(0, 10, 0, 10));
                l.setBackground(s ? tb.getSelectionBackground() : r % 2 == 0 ? CARD : new Color(0x16213B)); l.setForeground(s ? Color.WHITE : TEXT);
                return l;
            }
        });
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false); h.setPreferredSize(new Dimension(0, 34));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, false, false, r, c);
                l.setOpaque(true); l.setBackground(CARD2); l.setForeground(ACCENT); l.setFont(BOLD);
                l.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, LINE), new EmptyBorder(0, 10, 0, 10))); return l;
            }
        });
    }

    public static class FlatScrollBarUI extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors() { thumbColor = LINE; trackColor = CARD; }
        @Override protected JButton createDecreaseButton(int o) { return zero(); }
        @Override protected JButton createIncreaseButton(int o) { return zero(); }
        private JButton zero() { JButton b = new JButton(); b.setPreferredSize(new Dimension(0, 0)); return b; }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = (Graphics2D) g.create(); g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isThumbRollover() ? MUTED : new Color(0x3B4A6E)); g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8); g2.dispose();
        }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { g.setColor(CARD); g.fillRect(r.x, r.y, r.width, r.height); }
    }

    public static JScrollPane scroll(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(new LineBorder(LINE, 1, true)); sp.getViewport().setBackground(CARD); sp.setBackground(CARD);
        sp.getVerticalScrollBar().setUI(new FlatScrollBarUI()); sp.getHorizontalScrollBar().setUI(new FlatScrollBarUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0)); sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 10));
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    // ---------- dialogs ----------
    public static void info(Component p, String title, String msg) { dialog(p, title, msg, ACCENT, false); }
    public static void success(Component p, String title, String msg) { dialog(p, title, msg, GREEN, false); }
    public static void error(Component p, String title, String msg) { dialog(p, title, msg, DANGER, false); }
    public static boolean confirm(Component p, String title, String msg) { return dialog(p, title, msg, WARN, true); }

    private static boolean dialog(Component parent, String title, String msg, Color accent, boolean confirm) {
        Window w = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog d = new JDialog(w, title, Dialog.ModalityType.APPLICATION_MODAL);
        boolean[] ok = {false};
        JPanel root = new JPanel(new BorderLayout(0, 14)); root.setBackground(CARD);
        root.setBorder(new CompoundBorder(new MatteBorder(3, 0, 0, 0, accent), new EmptyBorder(18, 22, 16, 22)));
        root.add(label(title, BASE.deriveFont(Font.BOLD, 17f), accent), BorderLayout.NORTH);
        JTextArea t = new JTextArea(msg); t.setEditable(false); t.setLineWrap(true); t.setWrapStyleWord(true);
        t.setBackground(CARD); t.setForeground(TEXT); t.setFont(BASE.deriveFont(14f)); t.setColumns(36); t.setBorder(null);
        root.add(t, BorderLayout.CENTER);
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); b.setOpaque(false);
        if (confirm) { HButton no = button("Batal"); no.addActionListener(e -> d.dispose()); b.add(no); }
        HButton yes = primary(confirm ? "Ya, lanjutkan" : "OK"); yes.addActionListener(e -> { ok[0] = true; d.dispose(); }); b.add(yes);
        root.add(b, BorderLayout.SOUTH);
        d.setContentPane(root); d.pack(); d.setLocationRelativeTo(parent); d.getRootPane().setDefaultButton(yes); d.setVisible(true);
        return ok[0];
    }
}
