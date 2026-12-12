package hacklab.core;

/** Menyimpan pengguna yang sedang login. */
public final class Session {
    private static User current;
    private Session() {}
    public static void set(User u) { current = u; }
    public static User get() { return current; }
    public static int userId() { return current == null ? 0 : current.getId(); }
    public static void clear() { current = null; }
}
