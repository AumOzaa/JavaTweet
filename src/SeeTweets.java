import java.sql.*;

public class SeeTweets {
    public static void main(String[] args) throws SQLException {
        String url ="jdbc:mysql://localhost:3306/Tweetr";
        String user = "root";
        String password = "";

        Connection connection = DriverManager.getConnection(url,user,password);

        int id = 1;
//todo : Need to update the query
        String getFeedTweets = "SELECT t.*\n" +
                "    FROM tweets t\n" +
                "    WHERE \n" +
                "        (\n" +
                "            t.user_id IN (\n" +
                "                SELECT following_id\n" +
                "                FROM followers\n" +
                "                WHERE follower_id = ?\n" +
                "            )\n" +
                "            OR\n" +
                "            t.user_id IN (\n" +
                "                SELECT following_id\n" +
                "                FROM followers\n" +
                "                WHERE follower_id IN (\n" +
                "                    SELECT following_id\n" +
                "                    FROM followers\n" +
                "                    WHERE follower_id = ?\n" +
                "                )\n" +
                "            )\n" +
                "        )\n" +
                "        AND t.created_at >= NOW() - INTERVAL 90 HOUR\n" +
                "    ORDER BY t.created_at DESC";

        PreparedStatement preparedStatement = connection.prepareStatement(getFeedTweets);
        preparedStatement.setInt(1, 2); // Follower ID
        preparedStatement.setInt(2, 2); // Tweet author
        ResultSet resultSet = preparedStatement.executeQuery();

        while (resultSet.next()) {
            System.out.println("Tweet ID : " + resultSet.getInt(1));
            System.out.println("User ID : " + resultSet.getInt(2));
            System.out.println("Content : " + resultSet.getString(3));
            System.out.println("Posted At : " + resultSet.getString(4));
        }
    }
}
