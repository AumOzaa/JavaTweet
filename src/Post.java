import java.sql.Timestamp;

public class Post {

    // --- Member Variables ---
    private int postId;
    private int userId; // This MUST store the ID of the post's author
    private String username;
    private String content;
    private Timestamp createdAt;
    private byte[] postImage;
    private int likeCount;
    private int commentCount;

    // --- Constructor ---
    public Post(int postId, int userId, String username, String content, Timestamp createdAt) {
        this.postId = postId;
        this.userId = userId; // This line assigns the author's ID
        this.username = username;
        this.content = content;
        this.createdAt = createdAt;
        this.likeCount = 0;
        this.commentCount = 0;
    }

    // --- Getter and Setter Methods ---
    
    public int getPostId() { return postId; }
    public int getUserId() { return userId; } // This method returns the author's ID
    public String getUsername() { return username; }
    public String getContent() { return content; }
    public Timestamp getCreatedAt() { return createdAt; }
    public byte[] getPostImage() { return postImage; }
    public int getLikeCount() { return likeCount; }
    public int getCommentCount() { return commentCount; }

    public void setPostImage(byte[] postImage) { this.postImage = postImage; }
    public void setLikeCount(int likeCount) { this.likeCount = likeCount; }
    public void setCommentCount(int commentCount) { this.commentCount = commentCount; }
}