import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

public class Bookmarks {

    private JFrame frame;
    private JPanel timelinePanel;
    private int loggedInUserId;
    private PostService postService;

    public Bookmarks(int loggedInUserId) {
        this.loggedInUserId = loggedInUserId;
        this.postService = new PostService();

        frame = new JFrame("My Bookmarks - Twitter Clone");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(800, 900);
        frame.setLocationRelativeTo(null);

        // --- Main Container ---
        JPanel mainPanel = new JPanel(new BorderLayout());
        // Add a title label at the top
        JLabel titleLabel = new JLabel("Your Bookmarks");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        titleLabel.setBorder(new EmptyBorder(10, 10, 10, 10));
        mainPanel.add(titleLabel, BorderLayout.NORTH);
        
        // --- Timeline Panel (to be scrolled) ---
        timelinePanel = new JPanel();
        timelinePanel.setLayout(new BoxLayout(timelinePanel, BoxLayout.Y_AXIS));
        
        // --- The Scroll Pane ---
        JScrollPane scrollPane = new JScrollPane(timelinePanel);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        
        // Fetch and add bookmarked posts to the timelinePanel
        loadBookmarks(); 

        frame.add(mainPanel);
        frame.setVisible(true);
    }

    private void loadBookmarks() {
        timelinePanel.removeAll();

        // Call the new service method to get only bookmarked posts
        List<Post> bookmarkedPosts = postService.getBookmarkedPosts(loggedInUserId);

        // --- Handle the case where there are no bookmarks ---
        if (bookmarkedPosts.isEmpty()) {
            JLabel emptyLabel = new JLabel("You haven't bookmarked any posts yet.");
            emptyLabel.setFont(new Font("Arial", Font.ITALIC, 18));
            emptyLabel.setHorizontalAlignment(SwingConstants.CENTER);
            timelinePanel.setLayout(new BorderLayout()); // Change layout to center the label
            timelinePanel.add(emptyLabel, BorderLayout.CENTER);
        } else {
            // If there are bookmarks, display them
            timelinePanel.setLayout(new BoxLayout(timelinePanel, BoxLayout.Y_AXIS));
            for (Post post : bookmarkedPosts) {
                SinglePostPanel postPanel = new SinglePostPanel(post, loggedInUserId , this::loadBookmarks);
                timelinePanel.add(postPanel);
                timelinePanel.add(Box.createRigidArea(new Dimension(0, 5))); 
            }
        }

        timelinePanel.revalidate();
        timelinePanel.repaint();
    }
}