package hacklab.core;

/** Player mewarisi User dan memiliki XP serta rank. */
public class Player extends User {
    public Player(int id, String username, String fullName, String email) { super(id, username, fullName, email); }
    public int getXp() { return ProgressManager.getXp(getId()); }
    public String getRank() { return ProgressManager.rankFor(getXp()); }
    @Override public String getRoleLabel() { return "Player"; }
}
