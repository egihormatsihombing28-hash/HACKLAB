package hacklab.ui;

import hacklab.core.*;
import javax.swing.*;

/** Titik masuk aplikasi HACKLAB. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            LoginFrame login = new LoginFrame();
            login.setVisible(true);
            try { AuthService.ensureDefaultAccounts(); }
            catch (DatabaseException e) {
                Theme.error(login, "Database belum siap", "Tidak dapat terhubung ke MySQL.\n\n1. Jalankan MySQL di XAMPP\n2. Import database/hacklab_db.sql\n3. Pastikan mysql-connector-j ada di folder lib/\n\nDetail: " + e.getMessage());
            }
        });
    }
}
