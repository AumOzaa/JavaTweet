import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserService {

    public List<UserSearchResult> searchUsers(String query, int currentUserId, int limit) {
        List<UserSearchResult> results = new ArrayList<>();
        // The "%" is a wildcard. "kh%" will match "khushi", "kush", etc.
        String sql = "SELECT id, username, name FROM userAuth WHERE username LIKE ? AND id != ? LIMIT ?";
        
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, query + "%");
            stmt.setInt(2, currentUserId); // Exclude the user from their own search results
            stmt.setInt(3, limit);
            
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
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

    // --- NEW METHOD to get profile details for the edit form ---
    public ProfileDetails getProfileDetails(int userId) {
        String username = getUsernameForId(userId);
        if (username == null) return null;

        String sql = "SELECT * FROM user WHERE username = ?";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String description = rs.getString("description");
                Date birthdate = rs.getDate("birthdate");
                byte[] profilePic = null;
                Blob imageBlob = rs.getBlob("profilePic");
                if (imageBlob != null) {
                    profilePic = imageBlob.getBytes(1, (int) imageBlob.length());
                }
                return new ProfileDetails(description, birthdate, profilePic);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    // --- NEW HELPER METHOD (can be shared or duplicated) ---
    private String getUsernameForId(int userId) {
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            String sql = "SELECT username FROM userAuth WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getString("username");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}