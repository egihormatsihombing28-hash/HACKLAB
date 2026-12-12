package hacklab.core;

/** Admin mewarisi User (Inheritance). */
public class Admin extends User {
    public Admin(int id, String username, String fullName, String email) { super(id, username, fullName, email); }
    @Override public String getRoleLabel() { return "Administrator"; }
}
