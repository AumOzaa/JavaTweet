import java.sql.*;

public class SeeTweets {
    public static void main(String[] args) throws SQLException {
        String url ="jdbc:mysql://localhost:3306/Tweeeter";
        String user = "root";
        String password = "";

        Connection connection = DriverManager.getConnection(url,user,password);

        int id = 1;
//todo : Need to update the query
        String getFeedTweets = "SELECT t.tweet_id, t.user_id, t.content, t.created_at\n" +
                "        FROM tweets t\n" +
                "        JOIN followers f ON t.user_id = f.following_id\n" +
                "        LEFT JOIN seen_tweets st ON st.tweet_id = t.tweet_id AND st.user_id = ?\n" +
                "        WHERE f.follower_id = ?\n" +
                "          AND t.created_at >= DATE_SUB(NOW(), INTERVAL 48 HOUR)\n" +
                "          AND st.tweet_id IS NULL\n" +
                "        ORDER BY t.created_at DESC\n" +
                "        LIMIT 20;";

        PreparedStatement preparedStatement = connection.prepareStatement(getFeedTweets);
        preparedStatement.setInt(1,1);
        preparedStatement.setInt(2,1);
        ResultSet resultSet = preparedStatement.executeQuery();

        while (resultSet.next()) {
            System.out.println("Tweet ID : " + resultSet.getInt(1));
            System.out.println("User ID : " + resultSet.getInt(2));
            System.out.println("Content : " + resultSet.getString(3));
            System.out.println("Posted At : " + resultSet.getString(4));
        }
    }
}
