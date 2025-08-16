// This is a simple data class to hold the results of a user search.
public class UserSearchResult {
    private int id;
    private String username;
    private String name;

    public UserSearchResult(int id, String username, String name) {
        this.id = id;
        this.username = username;
        this.name = name;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getName() { return name; }

    // This is important! JList will use this method to display the name in the list.
    @Override
    public String toString() {
        return this.name + " (@" + this.username + ")";
    }
}