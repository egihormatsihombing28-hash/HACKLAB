package hacklab.ui;

import hacklab.core.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Halaman masuk dengan panel merek di kiri dan formulir login / pendaftaran pemain di kanan. */
public class LoginFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel forms = new JPanel(cards);
    private final JTextField user = Theme.field(), rName = Theme.field(), rEmail = Theme.field(), rUser = Theme.field();
    private final JPasswordField pass = Theme.field(new JPasswordField()), rPass = Theme.field(new JPasswordField());

    public LoginFrame() {
        super("HACKLAB - Cybersecurity Learning & Simulation Platform");
        setDefaultCloseOperation(EXIT_ON_CLOSE); setSize(980, 620); setResizable(false); setLocationRelativeTo(null);
        setLayout(new GridLayout(1, 2));
        add(new Brand());
        JPanel right = new JPanel(new GridBagLayout()); right.setBackground(Theme.BG);
        forms.setOpaque(false); forms.add(loginForm(), "login"); forms.add(registerForm(), "register");
        right.add(forms);
        add(right);
    }

    private JPanel loginForm() {
        JPanel p = col();
        p.add(Theme.title("Masuk")); p.add(Theme.muted("Gunakan akun admin atau pemain.")); p.add(Box.createVerticalStrut(22));
        p.add(Theme.muted("Username")); p.add(Box.createVerticalStrut(4)); p.add(user); p.add(Box.createVerticalStrut(12));
        p.add(Theme.muted("Password")); p.add(Box.createVerticalStrut(4)); p.add(pass); p.add(Box.createVerticalStrut(22));
        Theme.HButton login = Theme.primary("MASUK"); login.setAlignmentX(0f); login.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        login.addActionListener(e -> doLogin()); pass.addActionListener(e -> doLogin()); user.addActionListener(e -> pass.requestFocus());
        p.add(login); p.add(Box.createVerticalStrut(10));
        Theme.HButton reg = Theme.button("Daftar sebagai pemain baru"); reg.setAlignmentX(0f); reg.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        reg.addActionListener(e -> cards.show(forms, "register")); p.add(reg); p.add(Box.createVerticalStrut(22));
        JLabel hint = Theme.label("<html>Akun awal:  <b>admin</b> / admin123   |   <b>player</b> / player123<br>Ganti password setelah login pertama.</html>", Theme.BASE.deriveFont(12f), Theme.MUTED);
        hint.setAlignmentX(0f); p.add(hint);
        return p;
    }

    private JPanel registerForm() {
        JPanel p = col();
        p.add(Theme.title("Daftar Pemain")); p.add(Theme.muted("Buat akun untuk mulai belajar.")); p.add(Box.createVerticalStrut(16));
        for (Object[] r : new Object[][]{{"Nama lengkap", rName}, {"Email", rEmail}, {"Username (min. 3 karakter)", rUser}, {"Password (min. 8 karakter)", rPass}}) {
            p.add(Theme.muted((String) r[0])); p.add(Box.createVerticalStrut(3)); p.add((Component) r[1]); p.add(Box.createVerticalStrut(9));
        }
        Theme.HButton ok = Theme.primary("BUAT AKUN"); ok.setAlignmentX(0f); ok.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        ok.addActionListener(e -> {
            try {
                AuthService.register(rName.getText(), rEmail.getText(), rUser.getText(), new String(rPass.getPassword()));
                Theme.success(this, "Berhasil", "Akun dibuat. Silakan masuk."); user.setText(rUser.getText()); rPass.setText(""); cards.show(forms, "login");
            } catch (IllegalArgumentException ex) { Theme.info(this, "Periksa isian", ex.getMessage()); }
            catch (DatabaseException ex) { dbError(ex); }
        });
        Theme.HButton back = Theme.button("Kembali ke login"); back.setAlignmentX(0f); back.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        back.addActionListener(e -> cards.show(forms, "login"));
        p.add(Box.createVerticalStrut(6)); p.add(ok); p.add(Box.createVerticalStrut(8)); p.add(back);
        return p;
    }

    private static JPanel col() {
        JPanel p = new JPanel(); p.setOpaque(false); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setPreferredSize(new Dimension(340, 480));
        return p;
    }

    private void doLogin() {
        try {
            setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            User u = AuthService.login(user.getText(), new String(pass.getPassword()));
            dispose();
            (u instanceof Admin ? new AdminFrame(u) : new PlayerFrame((Player) u)).setVisible(true);
        } catch (IllegalArgumentException ex) { Theme.info(this, "Login gagal", ex.getMessage()); }
        catch (DatabaseException ex) { dbError(ex); }
        finally { setCursor(Cursor.getDefaultCursor()); }
    }

    private void dbError(DatabaseException ex) {
        Theme.error(this, "Database tidak dapat diakses", "Pastikan MySQL di XAMPP aktif dan hacklab_db sudah diimpor.\n\nDetail: " + ex.getMessage());
    }

    /** Panel merek: gradien, grid, nama aplikasi, dan 4 angka kunci. */
    private static class Brand extends JPanel {
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create(); g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, new Color(0x0A1630), w, h, new Color(0x0C3550))); g2.fillRect(0, 0, w, h);
            g2.setColor(new Color(255, 255, 255, 14)); for (int x = 0; x < w; x += 36) g2.drawLine(x, 0, x, h); for (int y = 0; y < h; y += 36) g2.drawLine(0, y, w, y);
            g2.setColor(new Color(0x22D3EE)); g2.setFont(new Font("Monospaced", Font.BOLD, 60)); g2.drawString("HACKLAB", 48, 190);
            g2.setColor(Theme.TEXT); g2.setFont(Theme.BASE.deriveFont(Font.BOLD, 17f)); g2.drawString("Cybersecurity Learning & Simulation Platform", 50, 225);
            g2.setColor(Theme.GREEN); g2.setFont(new Font("Monospaced", Font.PLAIN, 16)); g2.drawString("> Learn. Explore. Analyze. Secure._", 50, 262);
            String[][] st = {{"11", "Learning Paths"}, {"\u221E", "Percobaan latihan"}, {"2", "Jenis pengguna"}, {"24/7", "Akses materi"}};
            for (int i = 0; i < 4; i++) {
                int x = 50 + (i % 2) * 200, y = 340 + (i / 2) * 90;
                g2.setColor(new Color(255, 255, 255, 14)); g2.fillRoundRect(x - 8, y - 38, 184, 72, 16, 16);
                g2.setColor(Theme.ACCENT); g2.setFont(Theme.BASE.deriveFont(Font.BOLD, 28f)); g2.drawString(st[i][0], x + 6, y);
                g2.setColor(Theme.MUTED); g2.setFont(Theme.BASE.deriveFont(12f)); g2.drawString(st[i][1], x + 6, y + 20);
            }
            g2.setColor(Theme.MUTED); g2.setFont(Theme.BASE.deriveFont(11f)); g2.drawString("Semua praktik berjalan pada target simulasi, bukan sistem nyata.", 50, h - 30);
            g2.dispose();
        }
    }
}
