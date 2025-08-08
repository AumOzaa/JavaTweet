import java.util.*;
import java.util.Base64;

class Tweet {
    int id;
    String text;

    Tweet(int id, String text) {
        this.id = id;
        this.text = text;
    }
}

class BackendSimulator {
    private List<Tweet> tweets;

    public BackendSimulator() {
        tweets = new ArrayList<>();
        // Let's create 50 fake tweets
        for (int i = 50; i >= 1; i--) {
            tweets.add(new Tweet(i, "Tweet number " + i));
        }
    }

    // Returns a batch of tweets and the next cursor
    public Map<String, Object> getTweets(String cursorBase64, int batchSize) {
        int startIndex = 0;

        // Decode cursor if provided
        if (cursorBase64 != null && !cursorBase64.isEmpty()) {
            String decoded = new String(Base64.getDecoder().decode(cursorBase64));
            startIndex = Integer.parseInt(decoded);
        }

        int endIndex = Math.min(startIndex + batchSize, tweets.size());
        List<Tweet> batch = tweets.subList(startIndex, endIndex);

        // Encode next cursor
        String nextCursor = (endIndex < tweets.size()) ?
                Base64.getEncoder().encodeToString(String.valueOf(endIndex).getBytes()) : null;

        Map<String, Object> response = new HashMap<>();
        response.put("tweets", batch);
        response.put("cursor", nextCursor);
        return response;
    }
}

public class TwitterFeedSimulator {
    public static void main(String[] args) {
        BackendSimulator backend = new BackendSimulator();
        String cursor = null;
        int batchSize = 5;

        // Simulate infinite scrolling
        for (int page = 1; page <= 5; page++) {
            Map<String, Object> response = backend.getTweets(cursor, batchSize);
            List<Tweet> batch = (List<Tweet>) response.get("tweets");

            System.out.println("=== Page " + page + " ===");
            for (Tweet t : batch) {
                System.out.println(t.id + ": " + t.text);
            }

            cursor = (String) response.get("cursor");
            if (cursor == null) {
                System.out.println("No more tweets.");
                break;
            }
            System.out.println("Next cursor: " + cursor + "\n");
        }
    }
}
