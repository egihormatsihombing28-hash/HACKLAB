package hacklab.tools;

/** Membuat objek Tool dari nama kelas yang tersimpan di tabel tools (kolom tool_class). */
public final class ToolFactory {
    private ToolFactory() {}
    public static Tool create(String className) {
        try { return (Tool) Class.forName("hacklab.tools." + className).getDeclaredConstructor().newInstance(); }
        catch (ReflectiveOperationException | ClassCastException e) { throw new IllegalArgumentException("Tool '" + className + "' belum tersedia di aplikasi."); }
    }
}
