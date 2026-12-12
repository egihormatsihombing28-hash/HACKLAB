package hacklab.tools;

import hacklab.core.DatabaseManager;
import hacklab.ui.Theme;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/** Membaca data port simulasi dan menampilkan risiko serta rekomendasi pengamanan. */
public class PortInspector extends Tool {
    private static final Map<Integer, String[]> KB = new HashMap<>();
    static {
        KB.put(21, new String[]{"High", "FTP tanpa enkripsi. Ganti ke SFTP/FTPS dan nonaktifkan anonymous login."});
        KB.put(22, new String[]{"Medium", "Gunakan autentikasi kunci (key-based), nonaktifkan login root, batasi sumber IP."});
        KB.put(23, new String[]{"High", "Telnet tidak terenkripsi. Matikan dan gunakan SSH."});
        KB.put(53, new String[]{"Low", "Pastikan hanya melayani jaringan yang diizinkan dan nonaktifkan zone transfer publik."});
        KB.put(80, new String[]{"Low", "Alihkan (redirect) ke HTTPS dan aktifkan security header."});
        KB.put(443, new String[]{"Low", "Pastikan sertifikat valid dan TLS versi modern."});
        KB.put(445, new String[]{"High", "SMB sebaiknya tidak terbuka. Batasi dengan firewall dan patch rutin."});
        KB.put(3306, new String[]{"High", "Database tidak boleh terbuka luas. Batasi hanya dari server aplikasi."});
        KB.put(3389, new String[]{"High", "RDP: batasi via VPN, aktifkan MFA dan Network Level Authentication."});
    }

    public PortInspector() { super("Port Inspector", "Menganalisis port dan layanan dari data simulasi, lengkap dengan risiko dan rekomendasi."); }

    @Override public JPanel createPanel() {
        JComboBox<Theme.Item> box = Theme.combo(new JComboBox<>());
        for (Map<String, Object> m : DatabaseManager.get().rows("SELECT id,name,simulated_ip FROM lab_targets WHERE status='Active' ORDER BY code"))
            box.addItem(new Theme.Item(((Number) m.get("id")).intValue(), m.get("name") + "  (" + m.get("simulated_ip") + ")"));
        DefaultTableModel model = new DefaultTableModel(new String[]{"Port", "Proto", "State", "Service", "Risk", "Recommendation"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model); Theme.table(table);
        table.getColumnModel().getColumn(5).setPreferredWidth(420);
        table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component x = t.getDefaultRenderer(Object.class).getTableCellRendererComponent(t, v, s, f, r, c);
                String k = String.valueOf(v); x.setForeground(k.equals("High") ? Theme.DANGER : k.equals("Medium") ? Theme.WARN : k.equals("Low") ? Theme.GREEN : Theme.MUTED);
                x.setFont(Theme.BOLD); return x;
            }
        });
        JLabel status = Theme.muted("Pilih target lalu tekan Run Simulated Scan.");
        Theme.HButton run = Theme.primary("Run Simulated Scan");
        run.addActionListener(e -> {
            Theme.Item it = (Theme.Item) box.getSelectedItem(); if (it == null) return;
            Map<String, Object> t = DatabaseManager.get().row("SELECT ports FROM lab_targets WHERE id=?", it.id);
            List<String[]> rows = new ArrayList<>();
            for (String p : String.valueOf(t.get("ports")).split(";")) {
                String[] a = p.trim().split("/"); if (a.length < 4) continue;
                String[] kb = KB.get(Integer.parseInt(a[0]));
                boolean open = a[2].equals("open");
                rows.add(new String[]{a[0], a[1], a[2], a[3], open ? (kb == null ? "Info" : kb[0]) : "None",
                    open ? (kb == null ? "Tinjau kebutuhan layanan ini." : kb[1]) : a[2].equals("filtered") ? "Disaring firewall - tidak ada tindakan." : "Tidak ada layanan - tidak ada tindakan."});
            }
            model.setRowCount(0); run.setEnabled(false); status.setText("Scanning " + it.label + " ...");
            int[] i = {0};
            new javax.swing.Timer(220, ev -> {
                if (i[0] < rows.size()) model.addRow(rows.get(i[0]++));
                else { ((javax.swing.Timer) ev.getSource()).stop(); run.setEnabled(true);
                    long open = rows.stream().filter(r -> r[2].equals("open")).count();
                    status.setText("Selesai: " + rows.size() + " port diperiksa, " + open + " port open."); }
            }).start();
        });
        JPanel top = new JPanel(new BorderLayout(10, 0)); top.setOpaque(false); top.add(box, BorderLayout.CENTER); top.add(run, BorderLayout.EAST);
        JPanel body = new JPanel(new BorderLayout(0, 10)); body.setOpaque(false);
        body.add(top, BorderLayout.NORTH); body.add(Theme.scroll(table), BorderLayout.CENTER); body.add(status, BorderLayout.SOUTH);
        return frame(body);
    }
}
