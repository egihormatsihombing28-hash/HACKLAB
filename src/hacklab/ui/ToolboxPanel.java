package hacklab.ui;

import hacklab.core.*;
import hacklab.tools.*;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.Map;

/** Practice Mode: gunakan semua tools secara bebas tanpa misi. */
public class ToolboxPanel extends JPanel {
    private final JPanel stage = new JPanel(new BorderLayout());

    public ToolboxPanel() {
        super(new BorderLayout(14, 0)); setOpaque(false);
        DefaultListModel<Map<String, Object>> model = new DefaultListModel<>();
        for (Map<String, Object> r : DatabaseManager.get().rows("SELECT * FROM tools WHERE status='Active' ORDER BY code")) model.addElement(r);
        JList<Map<String, Object>> list = new JList<>(model); list.setBackground(Theme.CARD); list.setFixedCellHeight(70);
        list.setCellRenderer((l, v, i, sel, f) -> {
            JPanel p = new JPanel(); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); p.setBackground(sel ? Theme.CARD2 : Theme.CARD);
            p.setBorder(new CompoundBorder(new MatteBorder(0, sel ? 4 : 0, 1, 0, sel ? Theme.ACCENT : Theme.LINE), new EmptyBorder(8, 12, 8, 12)));
            p.add(Theme.label((String) v.get("name"), Theme.BOLD, sel ? Theme.ACCENT : Theme.TEXT));
            p.add(Theme.label("<html><body style='width:250px'>" + Theme.esc((String) v.get("description")) + "</body></html>", Theme.BASE.deriveFont(12f), Theme.MUTED));
            return p;
        });
        list.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || list.getSelectedValue() == null) return;
            stage.removeAll();
            try { stage.add(ToolFactory.create((String) list.getSelectedValue().get("tool_class")).createPanel()); }
            catch (IllegalArgumentException | DatabaseException ex) { stage.add(Theme.label(ex.getMessage(), Theme.BASE, Theme.DANGER)); }
            stage.revalidate(); stage.repaint();
        });
        JScrollPane ls = Theme.scroll(list); ls.setPreferredSize(new Dimension(320, 0));
        JPanel left = new JPanel(new BorderLayout(0, 8)); left.setOpaque(false);
        left.add(Theme.h2("Toolbox - Practice Mode"), BorderLayout.NORTH); left.add(ls, BorderLayout.CENTER); add(left, BorderLayout.WEST);
        stage.setBackground(Theme.BG);
        stage.add(Theme.label("<html><body style='width:420px'><h2 style='color:#22D3EE'>Pilih sebuah tool</h2>Practice Mode untuk eksplorasi bebas. Semua tool adalah simulasi di dalam aplikasi.</body></html>", Theme.BASE, Theme.MUTED));
        add(stage, BorderLayout.CENTER);
    }
}
