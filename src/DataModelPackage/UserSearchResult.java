package DataModelPackage;
public class UserSearchResult {
    private int id;
    private String username;
    private String name;

    public UserSearchResult(int id, String username, String name) {
        this.id = id;
        this.username = username;
        this.name = name;
    }

    public UserSearchResult() {

    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return this.name + " (@" + this.username + ")";
    }
}