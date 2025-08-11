import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) throws SQLException {
        //first make the table from DB.txt
        String url = "jdbc:mysql://localhost:3306/Tweetr";
        String user = "root";
        String password = "";
        Connection conn = DriverManager.getConnection(url,user,password);

        //todo : User ID will be added when the user will log in the database.
        int userId = 2; // id1 aum ka hain abhih ke liye
        int tweetId = 6; // yuvraj ka tweet hain

        //This one is for liking the tweet
        String sql = "INSERT IGNORE INTO liked_tweets (user_id, tweet_id) VALUES (?, ?)";
        PreparedStatement ps = conn.prepareStatement(sql);
        ps.setInt(1, userId);
        ps.setInt(2, tweetId);
        ps.executeUpdate();

        String sqlFollow = "INSERT IGNORE INTO liked_tweets (user_id, tweet_id) VALUES (?, ?)";
//        PreparedStatement ps = conn.prepareStatement(sql);
//        ps.setInt(1, userId);
//        ps.setInt(2, tweetId);
//        ps.executeUpdate();

        //this one is for unlike the tweet
//        String sql = "DELETE FROM liked_tweets WHERE user_id = ? AND tweet_id = ?";
//        PreparedStatement ps = conn.prepareStatement(sql);
//        ps.setInt(1, userId);
//        ps.setInt(2, tweetId);
//        ps.executeUpdate();

        // viewing users liked tweets
        String sql1 = "SELECT tweet_id FROM liked_tweets WHERE user_id = ? ORDER BY liked_at DESC";
        PreparedStatement ps1 = conn.prepareStatement(sql1);
        ps1.setInt(1, userId);
        ResultSet rs = ps1.executeQuery();

        List<Integer> likedTweetIds = new ArrayList<>(); // list run time chali jaeyegi
        while (rs.next()) {
            likedTweetIds.add(rs.getInt("tweet_id"));
        }

        System.out.println(likedTweetIds);



    }
}
