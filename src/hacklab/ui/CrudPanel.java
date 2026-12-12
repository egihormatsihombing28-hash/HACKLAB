package hacklab.ui;

import hacklab.core.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.regex.Pattern;

/** Panel CRUD generik yang dikendalikan oleh definisi field (dipakai semua menu Admin). */
public class CrudPanel extends JPanel {

    /** Definisi satu kolom pada formulir. */
    public static final class Field {
        enum Type { TEXT, AREA, NUMBER, COMBO, FK, PASSWORD, CURRENT_USER }
        final String column, label; final Type type; String[] options; String lookupSql; boolean required; int rows = 4;
        private Field(String c, String l, Type t) { column = c; label = l; type = t; }
        public static Field text(String c, String l, boolean req) { Field f = new Field(c, l, Type.TEXT); f.required = req; return f; }
        public static Field area(String c, String l, int rows) { Field f = new Field(c, l, Type.AREA); f.rows = rows; return f; }
        public static Field number(String c, String l) { return new Field(c, l, Type.NUMBER); }
        public static Field combo(String c, String l, String... opts) { Field f = new Field(c, l, Type.COMBO); f.options = opts; return f; }
        public static Field fk(String c, String l, String sql, boolean req) { Field f = new Field(c, l, Type.FK); f.lookupSql = sql; f.required = req; return f; }
        public static Field password(String c, String l) { return new Field(c, l, Type.PASSWORD); }
        public static Field currentUser(String c) { return new Field(c, "", Type.CURRENT_USER); }
        public Field required() { required = true; return this; }
    }

    private final DatabaseManager db = DatabaseManager.get();
    private final String title, table, listSql; private final Field[] fields;
    private final DefaultTableModel model = new DefaultTableModel() { @Override public boolean isCellEditable(int r, int c) { return false; } };
    private final JTable jt = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final JLabel count = Theme.muted("");
    private final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private boolean readOnly;

    public CrudPanel(String title, String table, String listSql, Field... fields) {
        super(new BorderLayout(0, 12)); this.title = title; this.table = table; this.listSql = listSql; this.fields = fields;
        setBackground(Theme.BG);
        Theme.table(jt); jt.setRowSorter(sorter);
        jt.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2 && !readOnly) edit(); } });

        JTextField search = Theme.field(); search.setPreferredSize(new Dimension(230, 36)); search.putClientProperty("JTextField.placeholderText", "Cari...");
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            void f() { String t = search.getText().trim(); sorter.setRowFilter(t.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(t))); updateCount(); }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { f(); } public void removeUpdate(javax.swing.event.DocumentEvent e) { f(); } public void changedUpdate(javax.swing.event.DocumentEvent e) { f(); }
        });
        Theme.HButton add = Theme.primary("+ Tambah"), ed = Theme.button("Ubah"), del = Theme.button("Hapus").tint(Theme.DANGER), ref = Theme.button("Refresh");
        add.addActionListener(e -> openForm(null)); ed.addActionListener(e -> edit()); del.addActionListener(e -> delete()); ref.addActionListener(e -> refresh());
        actions.setOpaque(false); actions.add(ref); actions.add(add); actions.add(ed); actions.add(del);

        JPanel head = new JPanel(new BorderLayout(10, 0)); head.setOpaque(false);
        JPanel left = new JPanel(); left.setOpaque(false); left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(Theme.h2(title)); left.add(count);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0)); right.setOpaque(false); right.add(search); right.add(actions);
        head.add(left, BorderLayout.WEST); head.add(right, BorderLayout.EAST);
        add(head, BorderLayout.NORTH); add(Theme.scroll(jt), BorderLayout.CENTER);
        refresh();
    }

    public CrudPanel readOnly() { readOnly = true; actions.removeAll(); Theme.HButton r = Theme.button("Refresh"); r.addActionListener(e -> refresh()); actions.add(r); return this; }

    public void refresh() {
        try {
            DatabaseManager.TableData d = db.table(listSql);
            Vector<String> cols = new Vector<>(); for (String c : d.columns) cols.add(pretty(c));
            Vector<Vector<Object>> rows = new Vector<>(); for (Object[] r : d.data) rows.add(new Vector<>(Arrays.asList(r)));
            model.setDataVector(rows, cols);
            if (model.getColumnCount() > 0) { jt.getColumnModel().getColumn(0).setMaxWidth(70); jt.getColumnModel().getColumn(0).setPreferredWidth(50); }
            updateCount();
        } catch (DatabaseException e) { Theme.error(this, "Database error", e.getMessage()); }
    }
    private void updateCount() { count.setText(jt.getRowCount() + " data"); }
    private static String pretty(String c) { return c.equals("id") ? "ID" : Character.toUpperCase(c.charAt(0)) + c.substring(1).replace('_', ' '); }

    private Integer selectedId() {
        int r = jt.getSelectedRow();
        if (r < 0) { Theme.info(this, "Pilih data", "Pilih satu baris pada tabel terlebih dahulu."); return null; }
        return ((Number) model.getValueAt(jt.convertRowIndexToModel(r), 0)).intValue();
    }
    private void edit() { Integer id = selectedId(); if (id != null) openForm(id); }

    private void delete() {
        Integer id = selectedId(); if (id == null) return;
        if (!Theme.confirm(this, "Hapus data", "Hapus data ID " + id + " dari " + title + "? Tindakan ini tidak dapat dibatalkan.")) return;
        try {
            db.execute("DELETE FROM " + table + " WHERE id=?", id);
            ProgressManager.log(Session.userId(), "DELETE", title + " #" + id + " dihapus");
            refresh();
        } catch (DatabaseException e) {
            String m = String.valueOf(e.getMessage()).toLowerCase();
            Theme.error(this, "Tidak dapat menghapus", m.contains("foreign key") ? "Data ini masih dipakai oleh data lain (relasi). Hapus atau ubah data terkait terlebih dahulu." : e.getMessage());
        }
    }

    private void openForm(Integer id) {
        Map<String, Object> existing = id == null ? null : db.row("SELECT * FROM " + table + " WHERE id=?", id);
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(this), (id == null ? "Tambah " : "Ubah ") + title, Dialog.ModalityType.APPLICATION_MODAL);
        Map<Field, JComponent> comps = new LinkedHashMap<>();
        JPanel form = new JPanel(new GridBagLayout()); form.setBackground(Theme.CARD); form.setBorder(new EmptyBorder(8, 8, 8, 8));
        GridBagConstraints c = new GridBagConstraints(); c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; c.gridx = 0; c.insets = new Insets(3, 4, 3, 4);
        int row = 0;
        for (Field f : fields) {
            if (f.type == Field.Type.CURRENT_USER) continue;
            JComponent comp; Object v = existing == null ? null : existing.get(f.column);
            switch (f.type) {
                case AREA: { JTextArea a = Theme.area(f.rows); if (v != null) a.setText(v.toString()); comp = a; break; }
                case COMBO: { JComboBox<String> b = Theme.combo(new JComboBox<>(f.options)); if (v != null) b.setSelectedItem(v.toString()); comp = b; break; }
                case FK: {
                    JComboBox<Theme.Item> b = Theme.combo(new JComboBox<>());
                    if (!f.required) b.addItem(new Theme.Item(0, "- tidak ada -"));
                    for (Map<String, Object> r : db.rows(f.lookupSql)) {
                        Theme.Item it = new Theme.Item(((Number) r.get("id")).intValue(), String.valueOf(r.get("label"))); b.addItem(it);
                        if (v != null && it.id == ((Number) v).intValue()) b.setSelectedItem(it);
                    }
                    comp = b; break;
                }
                case PASSWORD: comp = Theme.field(new JPasswordField()); break;
                case NUMBER: { JTextField t = Theme.field(); t.setText(v == null ? "0" : v.toString()); comp = t; break; }
                default: { JTextField t = Theme.field(); if (v != null) t.setText(v.toString()); comp = t; }
            }
            c.gridy = row++; c.anchor = GridBagConstraints.WEST;
            form.add(Theme.label(f.label + (f.required ? " *" : "") + (f.type == Field.Type.PASSWORD && id != null ? "  (kosongkan jika tidak diubah)" : ""), Theme.BASE.deriveFont(12f), Theme.MUTED), c);
            c.gridy = row++; form.add(f.type == Field.Type.AREA ? Theme.scroll(comp) : comp, c);
            comps.put(f, comp);
        }
        JScrollPane sp = new JScrollPane(form); sp.setBorder(null); sp.getViewport().setBackground(Theme.CARD);
        sp.getVerticalScrollBar().setUI(new Theme.FlatScrollBarUI()); sp.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        sp.setPreferredSize(new Dimension(560, Math.min(560, 70 + row * 34)));
        Theme.HButton save = Theme.primary("Simpan"), cancel = Theme.button("Batal");
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> { if (save(id, comps)) d.dispose(); });
        JPanel btn = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); btn.setBackground(Theme.CARD); btn.setBorder(new EmptyBorder(8, 8, 10, 12)); btn.add(cancel); btn.add(save);
        JPanel root = new JPanel(new BorderLayout()); root.setBackground(Theme.CARD); root.add(sp, BorderLayout.CENTER); root.add(btn, BorderLayout.SOUTH);
        d.setContentPane(root); d.pack(); d.setLocationRelativeTo(this); d.setVisible(true);
    }

    private boolean save(Integer id, Map<Field, JComponent> comps) {
        List<String> cols = new ArrayList<>(); List<Object> vals = new ArrayList<>();
        try {
            for (Field f : fields) {
                JComponent comp = comps.get(f);
                if (f.type == Field.Type.CURRENT_USER) { if (id == null) { cols.add(f.column); vals.add(Session.userId()); } continue; }
                Object v;
                switch (f.type) {
                    case AREA: v = ((JTextArea) comp).getText().trim(); break;
                    case COMBO: v = ((JComboBox<?>) comp).getSelectedItem(); break;
                    case FK: { Theme.Item it = (Theme.Item) ((JComboBox<?>) comp).getSelectedItem(); v = it == null || it.id == 0 ? null : it.id; break; }
                    case PASSWORD: { String p = new String(((JPasswordField) comp).getPassword());
                        if (p.isEmpty()) { if (id == null) throw new IllegalArgumentException(f.label + " wajib diisi."); continue; }
                        if (p.length() < 8) throw new IllegalArgumentException("Password minimal 8 karakter.");
                        v = PasswordUtil.hash(p); break; }
                    case NUMBER: { try { v = Integer.parseInt(((JTextField) comp).getText().trim()); } catch (NumberFormatException ex) { throw new IllegalArgumentException(f.label + " harus berupa angka."); } break; }
                    default: v = ((JTextField) comp).getText().trim();
                }
                if (f.required && (v == null || v.toString().isEmpty())) throw new IllegalArgumentException(f.label + " wajib diisi.");
                cols.add(f.column); vals.add(v);
            }
            if (id == null) {
                StringBuilder ph = new StringBuilder(); for (int i = 0; i < cols.size(); i++) ph.append(i == 0 ? "?" : ",?");
                db.execute("INSERT INTO " + table + " (" + String.join(",", cols) + ") VALUES (" + ph + ")", vals.toArray());
            } else {
                StringBuilder set = new StringBuilder(); for (int i = 0; i < cols.size(); i++) set.append(i == 0 ? "" : ",").append(cols.get(i)).append("=?");
                vals.add(id); db.execute("UPDATE " + table + " SET " + set + " WHERE id=?", vals.toArray());
            }
            ProgressManager.log(Session.userId(), id == null ? "CREATE" : "UPDATE", title + (id == null ? " ditambahkan" : " #" + id + " diubah"));
            refresh(); return true;
        } catch (IllegalArgumentException e) { Theme.info(this, "Periksa isian", e.getMessage()); }
        catch (DatabaseException e) {
            String m = String.valueOf(e.getMessage());
            Theme.error(this, "Gagal menyimpan", m.contains("Duplicate") ? "Kode / username sudah digunakan. Gunakan nilai yang unik." : m);
        }
        return false;
    }
}
