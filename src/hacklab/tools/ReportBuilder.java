package hacklab.tools;

import hacklab.core.ReportManager;
import hacklab.ui.Theme;
import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.time.LocalDate;

/** Membuat laporan hasil praktikum dan menyimpannya sebagai berkas teks. */
public class ReportBuilder extends Tool {
    public ReportBuilder() { super("Report Builder", "Susun laporan hasil praktikum / penetration testing simulasi lalu simpan sebagai berkas."); }

    @Override public JPanel createPanel() {
        JTextField title = Theme.field(), target = Theme.field();
        title.setText("Laporan Praktikum HACKLAB"); target.setText("LAB-WEB-SERVER (192.0.2.10)");
        JComboBox<String> risk = Theme.combo(new JComboBox<>(new String[]{"Low", "Medium", "High", "Critical"}));
        JTextArea findings = Theme.area(5), recs = Theme.area(5), preview = output();
        Theme.HButton gen = Theme.primary("Buat Pratinjau"), save = Theme.button("Simpan .txt");
        gen.addActionListener(e -> preview.setText("LAPORAN: " + title.getText() + "\nTanggal : " + LocalDate.now() + "\nTarget  : " + target.getText() + "\nRisiko  : " + risk.getSelectedItem()
            + "\n\nTEMUAN\n" + findings.getText() + "\n\nREKOMENDASI\n" + recs.getText() + "\n\nCatatan: seluruh pengujian dilakukan pada lingkungan simulasi HACKLAB.\n"));
        save.addActionListener(e -> {
            if (preview.getText().isEmpty()) { Theme.info(save, "Pratinjau kosong", "Tekan 'Buat Pratinjau' terlebih dahulu."); return; }
            JFileChooser fc = new JFileChooser(); fc.setSelectedFile(new File("laporan-hacklab.txt"));
            if (fc.showSaveDialog(save) == JFileChooser.APPROVE_OPTION) {
                try { ReportManager.save(preview.getText(), fc.getSelectedFile()); Theme.success(save, "Tersimpan", "Laporan disimpan ke:\n" + fc.getSelectedFile()); }
                catch (IOException ex) { Theme.error(save, "Gagal menyimpan", ex.getMessage()); }
            }
        });
        JPanel form = new JPanel(new GridBagLayout()); form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints(); c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; c.gridx = 0; c.insets = new Insets(2, 0, 2, 0);
        Component[] parts = {Theme.muted("Judul"), title, Theme.muted("Target"), target, Theme.muted("Tingkat risiko"), risk, Theme.muted("Temuan"), Theme.scroll(findings), Theme.muted("Rekomendasi"), Theme.scroll(recs)};
        for (int i = 0; i < parts.length; i++) { c.gridy = i; form.add(parts[i], c); }
        JPanel btn = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); btn.setOpaque(false); btn.add(gen); btn.add(save);
        JPanel left = new JPanel(new BorderLayout(0, 8)); left.setOpaque(false); left.add(Theme.scroll(form), BorderLayout.CENTER); left.add(btn, BorderLayout.SOUTH);
        JSplitPane sp = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, Theme.scroll(preview)); sp.setResizeWeight(0.5); sp.setBorder(null); sp.setBackground(Theme.BG);
        return frame(sp);
    }
}
