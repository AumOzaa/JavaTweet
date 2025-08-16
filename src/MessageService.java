import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MessageService {

    /**
     * Finds an existing 1-on-1 conversation between two users.
     * If one doesn't exist, it creates a new one.
     * @return The conversation_id.
     */
    public int findOrCreateConversation(int user1Id, int user2Id) {
        // First, try to find an existing conversation
        String findSql = "SELECT cp1.conversation_id " +
                         "FROM conversation_participants cp1 " +
                         "JOIN conversation_participants cp2 ON cp1.conversation_id = cp2.conversation_id " +
                         "WHERE cp1.user_id = ? AND cp2.user_id = ?";
        
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement findStmt = conn.prepareStatement(findSql);
            findStmt.setInt(1, user1Id);
            findStmt.setInt(2, user2Id);
            ResultSet rs = findStmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("conversation_id"); // Conversation already exists
            } else {
                // If no conversation is found, create a new one
                // 1. Create a new conversation entry
                String createConvSql = "INSERT INTO conversations () VALUES ()";
                PreparedStatement createStmt = conn.prepareStatement(createConvSql, Statement.RETURN_GENERATED_KEYS);
                createStmt.executeUpdate();
                
                ResultSet generatedKeys = createStmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    int newConversationId = generatedKeys.getInt(1);

                    // 2. Add both users to the participants table
                    String addParticipantsSql = "INSERT INTO conversation_participants (conversation_id, user_id) VALUES (?, ?), (?, ?)";
                    PreparedStatement addStmt = conn.prepareStatement(addParticipantsSql);
                    addStmt.setInt(1, newConversationId);
                    addStmt.setInt(2, user1Id);
                    addStmt.setInt(3, newConversationId);
                    addStmt.setInt(4, user2Id);
                    addStmt.executeUpdate();
                    
                    return newConversationId;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1; // Return -1 on error
    }

     // --- NEW METHOD TO FETCH MESSAGES FOR A CONVERSATION ---
    public List<String> getMessagesForConversation(int conversationId) {
        List<String> messages = new ArrayList<>();
        String sql = "SELECT m.message_content, ua.username " +
                     "FROM messages m " +
                     "JOIN userAuth ua ON m.sender_id = ua.id " +
                     "WHERE m.conversation_id = ? " +
                     "ORDER BY m.sent_at ASC";

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, conversationId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String message = "@" + rs.getString("username") + ": " + rs.getString("message_content");
                messages.add(message);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return messages;
    }

    // --- NEW METHOD TO SEND A MESSAGE ---
    public boolean sendMessage(int conversationId, int senderId, String content) {
        if (content == null || content.trim().isEmpty()) {
            return false;
        }
        String sql = "INSERT INTO messages (conversation_id, sender_id, message_content) VALUES (?, ?, ?)";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, conversationId);
            stmt.setInt(2, senderId);
            stmt.setString(3, content);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

     // --- NEW METHOD TO GET ALL CONVERSATIONS FOR A USER ---
     public List<ConversationSummary> getConversationsForUser(int userId) {
        List<ConversationSummary> conversations = new ArrayList<>();
        // This query finds all conversations a user is in, and groups the names
        // of the OTHER participants into a single string.
        String sql = "SELECT cp.conversation_id, GROUP_CONCAT(ua.username SEPARATOR ', ') AS participant_usernames " +
                     "FROM conversation_participants cp " +
                     "JOIN userAuth ua ON cp.user_id = ua.id " +
                     "WHERE cp.conversation_id IN (SELECT conversation_id FROM conversation_participants WHERE user_id = ?) " +
                     "AND cp.user_id != ? " +
                     "GROUP BY cp.conversation_id";

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            stmt.setInt(2, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                int convId = rs.getInt("conversation_id");
                String participants = "@" + rs.getString("participant_usernames").replace(", ", ", @");
                conversations.add(new ConversationSummary(convId, participants));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return conversations;
    }

}