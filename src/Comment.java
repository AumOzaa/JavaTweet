import java.sql.Timestamp;

public class Comment {

    private String username;
    private String content;
    private Timestamp commentedAt;

    public Comment(String username, String content, Timestamp commentedAt) {
        this.username = username;
        this.content = content;
        this.commentedAt = commentedAt;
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