import java.sql.Timestamp;

public class Post {

    private int postId;
    private int userId;
    private String username;
    private String content;
    private Timestamp createdAt;
    private byte[] postImage;
    private int likeCount;
    private int commentCount;

    public Post(int postId, int userId, String username, String content, Timestamp createdAt) {
        this.postId = postId;
        this.userId = userId;
        this.username = username;
        this.content = content;
        this.createdAt = createdAt;
        this.likeCount = 0;
        this.commentCount = 0;
    }

    public int getPostId() {
        return postId;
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

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public byte[] getPostImage() {
        return postImage;
    }

    public int getLikeCount() {
        return likeCount;
    }

    public int getCommentCount() {
        return commentCount;
    }

    public void setPostImage(byte[] postImage) {
        this.postImage = postImage;
    }

    public void setLikeCount(int likeCount) {
        this.likeCount = likeCount;
    }

    public void setCommentCount(int commentCount) {
        this.commentCount = commentCount;
    }
}