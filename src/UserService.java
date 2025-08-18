import java.sql.*;
import java.sql.Date;
import java.util.*;

public class UserService {

    public List<UserSearchResult> searchUsers(String query, int currentUserId, int limit) {
        //this was there earlier.
//        List<UserSearchResult> results = new ArrayList<>();
        // instead of it added manual implementation of the List by :
        ManualUserList results = new ManualUserList();
        String sql = "SELECT id, username, name FROM userAuth WHERE username LIKE ? AND id != ? LIMIT ?";
        
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, query + "%");
            stmt.setInt(2, currentUserId);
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

     public List<UserSearchResult> getFollowers(int userId) {
        List<UserSearchResult> followers = new ArrayList<>();
        String sql = "SELECT ua.id, ua.username, ua.name " +
                     "FROM userAuth ua " +
                     "JOIN followers f ON ua.id = f.follower_id " +
                     "WHERE f.following_id = ?";
        
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                followers.add(new UserSearchResult(
                    rs.getInt("id"),
                    rs.getString("username"),
                    rs.getString("name")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return followers;
    }
}