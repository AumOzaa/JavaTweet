import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.HashMap;
import java.util.Map;



public class PostService {

     // --- NEW METHOD FOR THE TIMELINE FEED ---
     public Map<String, Object> getTimelinePosts(int loggedInUserId, Timestamp cursor, int limit) {
        List<Post> posts = new ArrayList<>();
        Timestamp nextCursor = null;

        // This query fetches posts from users the loggedInUser follows, OR their own posts.
        // It uses the 'cursor' to get the next page of results.
        String sql = "SELECT " +
                     "    t.tweet_id, t.user_id, t.content, t.created_at, t.post_image, ua.username, " +
                     "    (SELECT COUNT(*) FROM liked_tweets WHERE tweet_id = t.tweet_id) AS like_count, " +
                     "    (SELECT COUNT(*) FROM comments WHERE tweet_id = t.tweet_id) AS comment_count " +
                     "FROM " +
                     "    tweets t " +
                     "JOIN " +
                     "    userAuth ua ON t.user_id = ua.id " +
                     "WHERE (t.user_id IN (SELECT following_id FROM followers WHERE follower_id = ?) OR t.user_id = ?) " +
                     (cursor != null ? "AND t.created_at < ? " : "") + // Add cursor condition if it exists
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
                // Logic to create Post objects is the same as before
                int postId = rs.getInt("tweet_id");
                int postAuthorId = rs.getInt("user_id");
                // ... create post object ...
                Post post = new Post(postId, postAuthorId, rs.getString("username"), rs.getString("content"), rs.getTimestamp("created_at"));
                post.setLikeCount(rs.getInt("like_count"));
                post.setCommentCount(rs.getInt("comment_count"));
                // ... handle image blob ...
                
                posts.add(post);
                nextCursor = rs.getTimestamp("created_at"); // The last timestamp becomes the next cursor
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("posts", posts);
        result.put("nextCursor", nextCursor);
        return result;
    }

    // --- NEW: METHOD FOR THE "FOR YOU" FEED ---
    public Map<String, Object> getForYouFeed(int loggedInUserId, Timestamp cursor, int limit) {
        List<Post> posts = new ArrayList<>();
        Timestamp nextCursor = null;

        // This is the advanced query to find posts from followed users AND followers of followed users,
        // while excluding posts the user has already seen.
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
                seenTweetIds.add(postId); // Keep track of the IDs we just fetched

                // Logic to create Post objects (same as before)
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
            
            // After fetching the posts, log them as "seen"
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

    // --- NEW: HELPER METHOD TO LOG SEEN TWEETS ---
    private void logSeenTweets(int userId, List<Integer> tweetIds) {
        String sql = "INSERT IGNORE INTO seen_tweets (user_id, tweet_id) VALUES (?, ?)";
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            for (Integer tweetId : tweetIds) {
                stmt.setInt(1, userId);
                stmt.setInt(2, tweetId);
                stmt.addBatch();
            }
            stmt.executeBatch(); // Execute all inserts at once for efficiency
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

     // --- NEW METHOD TO CREATE A POST ---
     public boolean createPost(int userId, String content,File imageFile) {
        // Basic validation
        if (content == null || content.trim().isEmpty()) {
            if (imageFile == null) return false;
            return false;
        }

        String sql = "INSERT INTO tweets (user_id, content,post_image) VALUES (?, ?,?)";
        FileInputStream fis = null;

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setString(2, content);

            // Handle the optional image file
            if (imageFile != null) {
                fis = new FileInputStream(imageFile);
                stmt.setBinaryStream(3, fis, (int) imageFile.length());
            } else {
                stmt.setNull(3, Types.BLOB);
            }

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0; // Return true if the insert was successful

        } catch (SQLException | IOException e) {
            e.printStackTrace();
            return false;
        }finally {
            // Ensure the file stream is closed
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
        // "INSERT IGNORE" prevents errors if the user already liked the post.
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

    // --- NEW METHOD TO GET ALL COMMENTS FOR A POST ---
    public List<Comment> getCommentsForPost(int postId) {
        List<Comment> comments = new ArrayList<>();
        // Join with userAuth to get the username of the commenter
        String sql = "SELECT c.content, c.commented_at, ua.username " +
                     "FROM comments c " +
                     "JOIN userAuth ua ON c.user_id = ua.id " +
                     "WHERE c.tweet_id = ? " +
                     "ORDER BY c.commented_at ASC";

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, postId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    String username = rs.getString("username");
                    String content = rs.getString("content");
                    Timestamp commentedAt = rs.getTimestamp("commented_at");
                    comments.add(new Comment(username, content, commentedAt));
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

    public List<Post> getBookmarkedPosts(int userId) {
        List<Post> posts = new ArrayList<>();
        // This query is similar to getAllPosts, but it starts by joining tweets
        // with bookmarks to filter for only the posts bookmarked by the logged-in user.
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

     // --- NEW METHOD TO GET POSTS FOR A SPECIFIC USER ---
     public List<Post> getPostsByUserId(int userId) {

        System.out.println("[DEBUG] PostService: Received request to get posts for userId: " + userId);

        List<Post> posts = new ArrayList<>();
        // This query is the same as getAllPosts but adds a "WHERE t.user_id = ?" clause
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
            
            stmt.setInt(1, userId); // Set the user ID parameter
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                // This logic to create Post objects is the same as in getAllPosts
                int postId = rs.getInt("tweet_id");
                int postAuthorId = rs.getInt("user_id"); // Correctly get the author's ID
                String username = rs.getString("username");
                String content = rs.getString("content");
                Timestamp createdAt = rs.getTimestamp("created_at");

                System.out.println("[DEBUG] PostService Loop: postAuthorId from DB is " + postAuthorId + ". Creating Post object...");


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

    // --- NEW FOLLOWER-RELATED METHODS ---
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

    // --- NEW HELPER METHOD TO GET FOLLOWER COUNT ---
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
}