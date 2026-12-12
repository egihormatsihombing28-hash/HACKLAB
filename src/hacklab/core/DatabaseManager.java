package hacklab.core;

import java.sql.*;
import java.util.*;

/** Singleton: seluruh koneksi dan operasi JDBC (selalu memakai PreparedStatement). */
public final class DatabaseManager {
    private static final DatabaseManager INSTANCE = new DatabaseManager();

    /** Hasil query untuk JTable: nama kolom + baris. */
    public static final class TableData {
        public final List<String> columns = new ArrayList<>();
        public final List<Object[]> data = new ArrayList<>();
    }

    private final String url, user, pass;

    private DatabaseManager() {
        url = "jdbc:mysql://" + env("HACKLAB_DB_HOST", "localhost") + ":" + env("HACKLAB_DB_PORT", "3306")
            + "/hacklab_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
        user = env("HACKLAB_DB_USER", "root");
        pass = env("HACKLAB_DB_PASS", "");
    }

    public static DatabaseManager get() { return INSTANCE; }
    private static String env(String k, String d) { String v = System.getenv(k); return v == null ? d : v; }

    public Connection connect() throws SQLException { return DriverManager.getConnection(url, user, pass); }

    private static void bind(PreparedStatement ps, Object[] p) throws SQLException {
        for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
    }

    public List<Map<String, Object>> rows(String sql, Object... p) {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                List<Map<String, Object>> out = new ArrayList<>();
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    for (int i = 1; i <= md.getColumnCount(); i++) m.put(md.getColumnLabel(i).toLowerCase(), rs.getObject(i));
                    out.add(m);
                }
                return out;
            }
        } catch (SQLException e) { throw new DatabaseException(e.getMessage(), e); }
    }

    public Map<String, Object> row(String sql, Object... p) {
        List<Map<String, Object>> r = rows(sql, p);
        return r.isEmpty() ? null : r.get(0);
    }

    public long count(String sql, Object... p) {
        Map<String, Object> r = row(sql, p);
        if (r == null) return 0;
        Object v = r.values().iterator().next();
        return v == null ? 0 : ((Number) v).longValue();
    }

    public TableData table(String sql, Object... p) {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                TableData t = new TableData();
                int n = md.getColumnCount();
                for (int i = 1; i <= n; i++) t.columns.add(md.getColumnLabel(i));
                while (rs.next()) {
                    Object[] r = new Object[n];
                    for (int i = 0; i < n; i++) r[i] = rs.getObject(i + 1);
                    t.data.add(r);
                }
                return t;
            }
        } catch (SQLException e) { throw new DatabaseException(e.getMessage(), e); }
    }

    /** INSERT/UPDATE/DELETE; mengembalikan jumlah baris terpengaruh. */
    public int execute(String sql, Object... p) {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            return ps.executeUpdate();
        } catch (SQLException e) { throw new DatabaseException(e.getMessage(), e); }
    }

    /** INSERT dan kembalikan ID yang dibuat. */
    public long insert(String sql, Object... p) {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, p);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { return k.next() ? k.getLong(1) : 0; }
        } catch (SQLException e) { throw new DatabaseException(e.getMessage(), e); }
    }

    public boolean ping() {
        try (Connection c = connect()) { return c.isValid(2); } catch (SQLException e) { return false; }
    }
}
