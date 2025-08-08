import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.sql.*;
import java.util.*;


public class Main {

    public static void main(String[] args) throws Exception {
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
            System.out.println("8. Add bookmark...");
            System.out.println("9. Delete bookmark");
            System.out.println("10. Exit");

            System.out.print("Enter choice: ");
            choice = sc.nextInt();

            switch (choice) {
                case 1:
//                    System.out.println("want to add picture?");
//                    System.out.println("yes/no/y/n");
//                    String choice2=sc.next();
//                    if (choice2.equalsIgnoreCase("yes")||choice2.equalsIgnoreCase("y")) {
//                        {
//                            System.out.println("will upload pic also");
//                            System.out.println("Enter  tweet_id");
//                            int tweetid3= sc.nextInt();
//                            System.out.println("Enter user_id");
//                            int userid=sc.nextInt();
//                            System.out.println("Enter content");
//                            String content =sc.nextLine();
//                            System.out.println("Enter image u want toinsert");
//                            String sql = "INSERT INTO tweets (user_id,tweet_id, content,created_at,picture) VALUES (?, ?,?,CURRENT_TIMESTAMP,?)";
//                            PreparedStatement ps = conn.prepareStatement(sql);
//                            ps.setInt(1,userid );
//                            ps.setInt(2,tweetid3);
//                            ps.setString(3,content);
//                            File f=new File()
//                            ps.executeUpdate();
//
//                        }

//                    } else if (choice2.equalsIgnoreCase("no")) {
//                        System.out.println("You said NO");
//                    } else {
//                        System.out.println("Invalid input");
//                    }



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
                case 8://bookmark
                    System.out.print("Enter Tweet ID to bookmark: ");
                    int bTweetId = sc.nextInt();
                    String tweetContent = "";
                    String fname="";
                    // Check if tweet exists and fetch content
                    String checkTweetSql = "SELECT content,picture FROM tweets WHERE tweet_id = ?";
                    PreparedStatement checkPs = conn.prepareStatement(checkTweetSql);
                    checkPs.setInt(1, bTweetId);
                    ResultSet tweetRs = checkPs.executeQuery();

                    while(tweetRs.next()) {
                        tweetContent = tweetRs.getString("content");
                        InputStream is=tweetRs.getBinaryStream(2);
                        System.out.println("Enter name of file where you wanna insert image");
                        fname=sc.next();
                        FileOutputStream fos=new FileOutputStream(fname);
                        int i;
                        while((i=is.read())!=-1)
                        {
                            fos.write(i);
                        }
                        fos.close();
                    }
                    // Insert into bookmarks table
                    String insertBookmarkSql = "INSERT INTO bookmarks (tweet_id, picture, content) VALUES (?, ?, ?)";
                    PreparedStatement bPs = conn.prepareStatement(insertBookmarkSql);
                    bPs.setInt(1, bTweetId);
                    File f=new File(fname);
                    byte[] pictureBytes = Files.readAllBytes(f.toPath());
                    bPs.setBytes(2, pictureBytes);
                    bPs.setString(3,tweetContent);
                    bPs.executeUpdate();

                case 9:
                    System.out.println("Enter bookmark_id to delete from bookmarks");
                    int bookmark_id= sc.nextInt();
                    sc.nextLine();
                    String deleteBookmarkSql = "DELETE FROM bookmarks WHERE bookmark_id = ?";
                    PreparedStatement dbPs = conn.prepareStatement(deleteBookmarkSql);
                    dbPs.setInt(1, bookmark_id);
                    int r=dbPs.executeUpdate();
                    if(r>0)
                    {
                        System.out.println("Deleted successfully");
                    }
                    else
                    {
                        System.out.println("not found");
                    }
                    break;

                case 10:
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
