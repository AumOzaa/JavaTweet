import java.sql.*;
import java.util.List; // Import the standard List interface

public class UserSearchService {

    /**
     * Searches for users and returns the results as a standard java.util.List.
     * Internally, this method uses our manually implemented List.
     */
    public List<UserSearchResult> searchUsers(String query, int currentUserId, int limit) {
        
        // We instantiate our concrete class, but the method returns the interface.
        // This is a core principle of object-oriented programming!
        List<UserSearchResult> results = new ManualUserList();

        String sql = "SELECT id, username, name FROM userAuth WHERE username LIKE ? AND id != ? LIMIT ?";
        
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, query + "%");
            stmt.setInt(2, currentUserId);
            stmt.setInt(3, limit);
            
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                // The add method works perfectly because we implemented it.
                results.add(new UserSearchResult(
                    rs.getInt("id"),
                    rs.getString("username"),
                    rs.getString("name")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return results;
    }

    // Example main method to test it
    public static void main(String[] args) {
        // Assume UserSearchResult.java and ManualUserList.java are compiled and available
        UserSearchService service = new UserSearchService();
        
        // The calling code just sees a standard List. It doesn't know or care
        // that we are using our custom ManualUserList under the hood.
        List<UserSearchResult> foundUsers = service.searchUsers("test", 0, 5);

        System.out.println("Found " + foundUsers.size() + " users.");

        // We can use all standard List operations, like a for-each loop or streams.
        for (UserSearchResult user : foundUsers) {
            System.out.println(user); // Uses the toString() method from UserSearchResult
        }
    }
}
