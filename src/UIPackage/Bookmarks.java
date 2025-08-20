package UIPackage;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import BackendService.*;
import DataModelPackage.*;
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

        JPanel mainPanel = new JPanel(new BorderLayout());
        JLabel titleLabel = new JLabel("Your Bookmarks");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        titleLabel.setBorder(new EmptyBorder(10, 10, 10, 10));
        mainPanel.add(titleLabel, BorderLayout.NORTH);
        
        timelinePanel = new JPanel();
        timelinePanel.setLayout(new BoxLayout(timelinePanel, BoxLayout.Y_AXIS));
        
        JScrollPane scrollPane = new JScrollPane(timelinePanel);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        
        loadBookmarks(); 

        frame.add(mainPanel);
        frame.setVisible(true);
    }

    private void loadBookmarks() {
        timelinePanel.removeAll();

        List<Post> bookmarkedPosts = postService.getBookmarkedPosts(loggedInUserId);

        if (bookmarkedPosts.isEmpty()) {
            timelinePanel.setLayout(new BorderLayout());
            JLabel emptyLabel = new JLabel("You haven't bookmarked any posts yet.");
            emptyLabel.setFont(new Font("Arial", Font.ITALIC, 18));
            emptyLabel.setHorizontalAlignment(SwingConstants.CENTER);
            timelinePanel.add(emptyLabel, BorderLayout.CENTER);
        } else {
            timelinePanel.setLayout(new BoxLayout(timelinePanel, BoxLayout.Y_AXIS));
            for (Post post : bookmarkedPosts) {
                SinglePostPanel postPanel = new SinglePostPanel(post, loggedInUserId, this::loadBookmarks);
                timelinePanel.add(postPanel);
                timelinePanel.add(Box.createRigidArea(new Dimension(0, 5))); 
            }
            timelinePanel.add(Box.createVerticalGlue());
        }

        timelinePanel.revalidate();
        timelinePanel.repaint();
    }
}