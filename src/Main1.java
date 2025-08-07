import java.sql.*;
import java.util.*;

public class Main1 {

    public static void main(String[] args) throws SQLException {
        Scanner sc = new Scanner(System.in);

        String url = "jdbc:mysql://localhost:3306/twitterfunctions";
        String user = "root";
        String password = "";
        Connection conn = DriverManager.getConnection(url, user, password);

        int choice;
        while (true) {
            System.out.println("\n--- Twitter Clone Menu ---");
            System.out.println("1. Post");
            System.out.println("2. Like a Tweet");
            System.out.println("3. Dislike a Tweet");
            System.out.println("4. Add Comment");
            System.out.println("5. Delete Comment");
            System.out.println("6. View Comments on a Tweet");
            System.out.println("7. add user");
            System.out.println("8. Exit");
            System.out.print("Enter choice: ");
            choice = sc.nextInt();

            switch (choice) {
                case 1:
//                    System.out.println("Enter  tweet_id");
//                    int tweetid2= sc.nextInt();
//                    System.out.println("Enter user_id");
//                    int userid=sc.nextInt();
//                    System.out.println("Enter content");
//                    String sql = "INSERT INTO tweets (user_id,tweet_id, content,created_at,picture) VALUES (?, ?,?,?,?)";
//                    PreparedStatement ps = conn.prepareStatement(sql);
//                    ps.setInt(1,userid );
//                    ps.setString(2,tweetid3);
//                    ps.executeUpdate();

                    break;

                case 2: // Like
                    System.out.print("Enter your User ID: ");
                    int userId = sc.nextInt();
                    System.out.print("Enter Tweet ID to like: ");
                    int tweetId = sc.nextInt();

                    String likeSql = "INSERT IGNORE INTO liked_tweets (user_id, tweet_id) VALUES (?, ?)";
                    PreparedStatement likePs = conn.prepareStatement(likeSql);
                    likePs.setInt(1, userId);
                    likePs.setInt(2, tweetId);
                    likePs.executeUpdate();
                    System.out.println("Tweet liked successfully.");
                    break;

                case 3: // Dislike
                    System.out.print("Enter your User ID: ");
                    int userIdD = sc.nextInt();
                    System.out.print("Enter Tweet ID to unlike: ");
                    int tweetIdD = sc.nextInt();

                    String dislikeSql = "DELETE FROM liked_tweets WHERE user_id = ? AND id = ?";
                    PreparedStatement dislikePs = conn.prepareStatement(dislikeSql);
                    dislikePs.setInt(1, userIdD);
                    dislikePs.setInt(2, tweetIdD);
                    int rowsAffected = dislikePs.executeUpdate();
                    if (rowsAffected > 0) {
                        System.out.println("Tweet unliked successfully.");
                    } else {
                        System.out.println("No like found to remove.");
                    }
                    break;

                case 4: // Add Comment
                    System.out.print("Enter your User ID: ");
                    int userId1 = sc.nextInt();
                    System.out.print("Enter Tweet ID to comment on: ");
                    int tweetId1 = sc.nextInt();
                    sc.nextLine(); // consume leftover newline
                    System.out.print("Enter your comment: ");
                    String commentText = sc.nextLine();

                    String commentSql = "INSERT INTO comments (user_id, tweet_id, content, commented_at) VALUES (?, ?, ?, CURRENT_TIMESTAMP)";
                    PreparedStatement commentPs = conn.prepareStatement(commentSql);
                    commentPs.setInt(1, userId1);
                    commentPs.setInt(2, tweetId1);
                    commentPs.setString(3, commentText);
                    commentPs.executeUpdate();
                    System.out.println("Comment added successfully.");
                    break;

                case 5: // Delete Comment
                    System.out.print("Enter Comment ID to delete: ");
                    int commentId = sc.nextInt();

                    String deleteCommentSql = "DELETE FROM comments WHERE tweet_id = ?";
                    PreparedStatement deletePs = conn.prepareStatement(deleteCommentSql);
                    deletePs.setInt(1, commentId);
                    int del = deletePs.executeUpdate();
                    if (del > 0) {
                        System.out.println("Comment deleted successfully.");
                    } else {
                        System.out.println("Comment not found.");
                    }
                    break;

                case 6: // View Comments using Linked List
                    System.out.print("Enter Tweet ID to view comments: ");
                    int tweetId2 = sc.nextInt();

                    String fetchCommentsSql = "SELECT content FROM comments WHERE tweet_id = ? ORDER BY commented_at ASC";
                    PreparedStatement fetchCommentsPs = conn.prepareStatement(fetchCommentsSql);
                    fetchCommentsPs.setInt(1, tweetId2);
                    ResultSet commentRs = fetchCommentsPs.executeQuery();

                    CommentLinkedList commentList = new CommentLinkedList();
                    while (commentRs.next()) {
                        String content = commentRs.getString("content");
                        commentList.addComment(new Comment(content));
                    }

                    System.out.println("Comments on Tweet ID " + tweetId2 + ":");
                    commentList.printComments();
                    break;

                case 7:
                    System.out.println("Exiting...");
                    conn.close();
                    sc.close();
                    return;

                default:
                    System.out.println("Invalid choice!");
            }
        }
    }
}
