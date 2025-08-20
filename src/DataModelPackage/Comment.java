package DataModelPackage;
import java.sql.Timestamp;

public class Comment {
    private int userId;
    private String username;
    private String content;
    private Timestamp commentedAt;

    public Comment(int userId, String username, String content, Timestamp commentedAt) {
        this.userId = userId;
        this.username = username;
        this.content = content;
        this.commentedAt = commentedAt;
    }

    public int getUserId() { 
        return userId; 
    }

    public String getUsername() {
        return username;
    }

    public String getContent() {
        return content;
    }

    public Timestamp getCommentedAt() {
        return commentedAt;
    }
}