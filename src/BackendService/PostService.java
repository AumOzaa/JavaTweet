package BackendService;
import java.io.*;
import java.sql.*;
import java.util.*;

import DataModelPackage.*;

public class PostService {
// done for following feed.
    public Map<String, Object> getTimelinePosts(int loggedInUserId, Timestamp cursor, int limit) {
        List<Post> posts = new ArrayList<>();
        Timestamp nextCursor = null;

        String sql = "SELECT " +
                     "    t.tweet_id, t.user_id, t.content, t.created_at, t.post_image, ua.username, " +
                     "    (SELECT COUNT(*) FROM liked_tweets WHERE tweet_id = t.tweet_id) AS like_count, " +
                     "    (SELECT COUNT(*) FROM comments WHERE tweet_id = t.tweet_id) AS comment_count " +
                     "FROM " +
                     "    tweets t " +
                     "JOIN " +
                     "    userAuth ua ON t.user_id = ua.id " +
                     "WHERE (t.user_id IN (SELECT following_id FROM followers WHERE follower_id = ?) OR t.user_id = ?) " +
                     (cursor != null ? "AND t.created_at < ? " : "") +
                     "ORDER BY t.created_at DESC " +
                     "LIMIT ?";

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, loggedInUserId);
            stmt.setInt(2, loggedInUserId);
            int paramIndex = 3;
            if (cursor != null) {
                stmt.setTimestamp(paramIndex++, cursor);
            }
            stmt.setInt(paramIndex, limit);
            
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                int postId = rs.getInt("tweet_id");
                int postAuthorId = rs.getInt("user_id");
                Post post = new Post(postId, postAuthorId, rs.getString("username"), rs.getString("content"), rs.getTimestamp("created_at"));
                post.setLikeCount(rs.getInt("like_count"));
                post.setCommentCount(rs.getInt("comment_count"));
                
                Blob imageBlob = rs.getBlob("post_image");
                if (imageBlob != null) {
                    byte[] imageBytes = imageBlob.getBytes(1, (int) imageBlob.length());
                    post.setPostImage(imageBytes);
                }
                
                posts.add(post);
                nextCursor = rs.getTimestamp("created_at");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("posts", posts);
        result.put("nextCursor", nextCursor);
        return result;
    }

    public Map<String, Object> getForYouFeed(int loggedInUserId, Timestamp cursor, int limit) {
        List<Post> posts = new ArrayList<>();
        Timestamp nextCursor = null;
        String sql = "SELECT " +
                     "    t.tweet_id, t.user_id, t.content, t.created_at, t.post_image, ua.username, " +
                     "    (SELECT COUNT(*) FROM liked_tweets WHERE tweet_id = t.tweet_id) AS like_count, " +
                     "    (SELECT COUNT(*) FROM comments WHERE tweet_id = t.tweet_id) AS comment_count " +
                     "FROM tweets t " +
                     "JOIN userAuth ua ON t.user_id = ua.id " +
                     "WHERE t.tweet_id NOT IN (SELECT tweet_id FROM seen_tweets WHERE user_id = ?) " +
                     (cursor != null ? "AND t.created_at < ? " : "") +
                     "ORDER BY t.created_at DESC " +
                     "LIMIT ?";

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, loggedInUserId);
            int paramIndex = 2;
            if (cursor != null) {
                stmt.setTimestamp(paramIndex++, cursor);
            }
            stmt.setInt(paramIndex, limit);

            ResultSet rs = stmt.executeQuery();
            List<Integer> seenTweetIds = new ArrayList<>();

            while (rs.next()) {
                int postId = rs.getInt("tweet_id");
                seenTweetIds.add(postId);
                Post post = new Post(postId, rs.getInt("user_id"), rs.getString("username"), rs.getString("content"), rs.getTimestamp("created_at"));
                post.setLikeCount(rs.getInt("like_count"));
                post.setCommentCount(rs.getInt("comment_count"));

                Blob imageBlob = rs.getBlob("post_image");
                if (imageBlob != null) {
                    byte[] imageBytes = imageBlob.getBytes(1, (int) imageBlob.length());
                    post.setPostImage(imageBytes);
                }
                posts.add(post);
                nextCursor = rs.getTimestamp("created_at");
            }
            
            if (!seenTweetIds.isEmpty()) {
                logSeenTweets(loggedInUserId, seenTweetIds);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("posts", posts);
        result.put("nextCursor", nextCursor);
        return result;
    }

    private void logSeenTweets(int userId, List<Integer> tweetIds) {
        String sql = "INSERT IGNORE INTO seen_tweets (user_id, tweet_id) VALUES (?, ?)";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            for (Integer tweetId : tweetIds) {
                stmt.setInt(1, userId);
                stmt.setInt(2, tweetId);
                stmt.addBatch();
            }
            stmt.executeBatch();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

     public boolean createPost(int userId, String content, File imageFile) {
        if (content == null || content.trim().isEmpty()) {
            if (imageFile == null) return false;
        }

        String sql = "INSERT INTO tweets (user_id, content, post_image) VALUES (?, ?, ?)";
        FileInputStream fis = null;

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setString(2, content);

            if (imageFile != null) {
                fis = new FileInputStream(imageFile);
                stmt.setBinaryStream(3, fis, (int) imageFile.length());
            } else {
                stmt.setNull(3, Types.BLOB);
            }

            return stmt.executeUpdate() > 0;

        } catch (SQLException | IOException e) {
            e.printStackTrace();
            return false;
        } finally {
            if (fis != null) {
                try {
                    fis.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public void likePost(int userId, int postId) {
        String sql = "INSERT IGNORE INTO liked_tweets (user_id, tweet_id) VALUES (?, ?)";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, postId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void unlikePost(int userId, int postId) {
        String sql = "DELETE FROM liked_tweets WHERE user_id = ? AND tweet_id = ?";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, postId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean hasUserLikedPost(int userId, int postId) {
        String sql = "SELECT COUNT(*) FROM liked_tweets WHERE user_id = ? AND tweet_id = ?";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, postId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean addComment(int userId, int postId, String content) {
        if (content == null || content.trim().isEmpty()) {
            return false;
        }
        String sql = "INSERT INTO comments (user_id, tweet_id, content) VALUES (?, ?, ?)";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, postId);
            stmt.setString(3, content);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Comment> getCommentsForPost(int postId) {
        List<Comment> comments = new ArrayList<>();
        String sql = "SELECT c.content, c.commented_at, ua.id, ua.username " +
                     "FROM comments c " +
                     "JOIN userAuth ua ON c.user_id = ua.id " +
                     "WHERE c.tweet_id = ? " +
                     "ORDER BY c.commented_at ASC";

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, postId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    comments.add(new Comment(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("content"),
                        rs.getTimestamp("commented_at")
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return comments;
    }

    public int getCommentCount(int postId) {
        String sql = "SELECT COUNT(*) FROM comments WHERE tweet_id = ?";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, postId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public void addBookmark(int userId, int postId) {
        String sql = "INSERT IGNORE INTO bookmarks (user_id, tweet_id) VALUES (?, ?)";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, postId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void removeBookmark(int userId, int postId) {
        String sql = "DELETE FROM bookmarks WHERE user_id = ? AND tweet_id = ?";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, postId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean hasUserBookmarkedPost(int userId, int postId) {
        String sql = "SELECT COUNT(*) FROM bookmarks WHERE user_id = ? AND tweet_id = ?";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, postId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public ManualUserList<Post> getBookmarkedPosts(int userId) {
        ManualUserList<Post> posts = new ManualUserList<>();
        String sql = "SELECT " +
                     "    t.tweet_id, t.user_id, t.content, t.created_at, t.post_image, ua.username, " +
                     "    (SELECT COUNT(*) FROM liked_tweets WHERE tweet_id = t.tweet_id) AS like_count, " +
                     "    (SELECT COUNT(*) FROM comments WHERE tweet_id = t.tweet_id) AS comment_count " +
                     "FROM " +
                     "    tweets t " +
                     "JOIN " +
                     "    userAuth ua ON t.user_id = ua.id " +
                     "JOIN " +
                     "    bookmarks b ON t.tweet_id = b.tweet_id " +
                     "WHERE " +
                     "    b.user_id = ? " +
                     "ORDER BY " +
                     "    b.bookmarked_at DESC";

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                int postId = rs.getInt("tweet_id");
                int postAuthorId = rs.getInt("user_id");
                String username = rs.getString("username");
                String content = rs.getString("content");
                Timestamp createdAt = rs.getTimestamp("created_at");

                Post post = new Post(postId, postAuthorId, username, content, createdAt);
                post.setLikeCount(rs.getInt("like_count"));
                post.setCommentCount(rs.getInt("comment_count"));

                Blob imageBlob = rs.getBlob("post_image");
                if (imageBlob != null) {
                    byte[] imageBytes = imageBlob.getBytes(1, (int) imageBlob.length());
                    post.setPostImage(imageBytes);
                }
                posts.add(post);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return posts;
    }

     public List<Post> getPostsByUserId(int userId) {
        List<Post> posts = new ArrayList<>();
        String sql = "SELECT " +
                     "    t.tweet_id, t.user_id, t.content, t.created_at, t.post_image, ua.username, " +
                     "    (SELECT COUNT(*) FROM liked_tweets WHERE tweet_id = t.tweet_id) AS like_count, " +
                     "    (SELECT COUNT(*) FROM comments WHERE tweet_id = t.tweet_id) AS comment_count " +
                     "FROM " +
                     "    tweets t " +
                     "JOIN " +
                     "    userAuth ua ON t.user_id = ua.id " +
                     "WHERE t.user_id = ? " +
                     "GROUP BY " +
                     "    t.tweet_id " +
                     "ORDER BY " +
                     "    t.created_at DESC";

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                int postId = rs.getInt("tweet_id");
                int postAuthorId = rs.getInt("user_id");
                String username = rs.getString("username");
                String content = rs.getString("content");
                Timestamp createdAt = rs.getTimestamp("created_at");
                Post post = new Post(postId, postAuthorId, username, content, createdAt);
                post.setLikeCount(rs.getInt("like_count"));
                post.setCommentCount(rs.getInt("comment_count"));

                Blob imageBlob = rs.getBlob("post_image");
                if (imageBlob != null) {
                    byte[] imageBytes = imageBlob.getBytes(1, (int) imageBlob.length());
                    post.setPostImage(imageBytes);
                }
                posts.add(post);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return posts;
    }
     
                
    public void followUser(int followerId, int followingId) {
        String sql = "INSERT IGNORE INTO followers (follower_id, following_id) VALUES (?, ?)";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, followerId);
            stmt.setInt(2, followingId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    public void unfollowUser(int followerId, int followingId) {
        String sql = "DELETE FROM followers WHERE follower_id = ? AND following_id = ?";
         try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, followerId);
            stmt.setInt(2, followingId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    public boolean isFollowing(int followerId, int followingId) {
        String sql = "SELECT COUNT(*) FROM followers WHERE follower_id = ? AND following_id = ?";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, followerId);
            stmt.setInt(2, followingId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public int getFollowerCount(int userId) {
        String sql = "SELECT COUNT(*) FROM followers WHERE following_id = ?";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public void repostTweet(int userId, int tweetId) {
        String sql = "INSERT IGNORE INTO reposts (user_id, tweet_id) VALUES (?, ?)";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, tweetId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void undoRepost(int userId, int tweetId) {
        String sql = "DELETE FROM reposts WHERE user_id = ? AND tweet_id = ?";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, tweetId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean hasUserReposted(int userId, int tweetId) {
        String sql = "SELECT COUNT(*) FROM reposts WHERE user_id = ? AND tweet_id = ?";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, tweetId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private int getLikeCount(int postId) {
        String sql = "SELECT COUNT(*) FROM liked_tweets WHERE tweet_id = ?";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, postId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public List<Post> getUserProfileTimeline(int profileUserId) {
        List<Post> posts = new ArrayList<>();
        String sql = "(SELECT t.tweet_id, t.user_id, t.content, t.created_at, t.post_image, ua.username, " +
                     "       NULL AS reposter_username, " +
                     "       t.created_at AS order_date, " +
                     "       (SELECT COUNT(*) FROM liked_tweets WHERE tweet_id = t.tweet_id) AS like_count, " +
                     "       (SELECT COUNT(*) FROM comments WHERE tweet_id = t.tweet_id) AS comment_count " +
                     "FROM tweets t JOIN userAuth ua ON t.user_id = ua.id WHERE t.user_id = ?) " +
                     "UNION " +
                     "(SELECT t.tweet_id, t.user_id, t.content, t.created_at, t.post_image, ua.username, " +
                     "       reposter.username AS reposter_username, " +
                     "       r.reposted_at AS order_date, " +
                     "       (SELECT COUNT(*) FROM liked_tweets WHERE tweet_id = t.tweet_id) AS like_count, " +
                     "       (SELECT COUNT(*) FROM comments WHERE tweet_id = t.tweet_id) AS comment_count " +
                     "FROM tweets t JOIN userAuth ua ON t.user_id = ua.id " +
                     "JOIN reposts r ON t.tweet_id = r.tweet_id " +
                     "JOIN userAuth reposter ON r.user_id = reposter.id " +
                     "WHERE r.user_id = ?) " +
                     "ORDER BY order_date DESC";

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, profileUserId);
            stmt.setInt(2, profileUserId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                int postId = rs.getInt("tweet_id");
                int postAuthorId = rs.getInt("user_id");
                String username = rs.getString("username");
                String content = rs.getString("content");
                Timestamp createdAt = rs.getTimestamp("created_at");

                Post post = new Post(postId, postAuthorId, username, content, createdAt);
                post.setLikeCount(rs.getInt("like_count"));
                post.setCommentCount(rs.getInt("comment_count"));

                Blob imageBlob = rs.getBlob("post_image");
                if (imageBlob != null) {
                    byte[] imageBytes = imageBlob.getBytes(1, (int) imageBlob.length());
                    post.setPostImage(imageBytes);
                }

                String reposter = rs.getString("reposter_username");
                if (reposter != null) {
                    post.setRepostedByUsername(reposter);
                }
                posts.add(post);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return posts;
    }
}