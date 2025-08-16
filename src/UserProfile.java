import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.sql.*;
import javax.imageio.ImageIO;

public class UserProfile {

    private JFrame frame;
    private int loggedInUserId;
    private int profileUserId; // The ID of the user whose profile is being shown
    private JPanel timelinePanel;
    private PostService postService;
    private JLabel followersLabel;



    public UserProfile(String username,int loggedInUserId) {
        this.loggedInUserId=loggedInUserId;
        this.postService = new PostService();
        frame = new JFrame("Profile: " + username + " - Twitter Clone");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(20, 50, 20, 50));
        frame.add(mainPanel);

        // --- TOP PANEL ---
        JPanel topPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);

        JLabel profilePicLabel = new JLabel();
        profilePicLabel.setPreferredSize(new Dimension(150, 150));
        profilePicLabel.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridheight = 2;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        topPanel.add(profilePicLabel, gbc);

        JLabel usernameLabel = new JLabel("@" + username);
        usernameLabel.setFont(new Font("Arial", Font.BOLD, 28));
        gbc.gridx = 1; gbc.gridy = 0; gbc.gridheight = 1;
        gbc.anchor = GridBagConstraints.WEST;
        topPanel.add(usernameLabel, gbc);

        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JLabel birthdateLabel = new JLabel("Born: Loading...");
        followersLabel = new JLabel("Followers: 0"); // Just a placeholder
        statsPanel.add(birthdateLabel);
        statsPanel.add(new JLabel(" | "));
        statsPanel.add(followersLabel);
        gbc.gridx = 1; gbc.gridy = 1;
        topPanel.add(statsPanel, gbc);
        mainPanel.add(topPanel, BorderLayout.NORTH);

         // This button only appears if you are viewing your own profile.
         if (loggedInUserId == profileUserId) { // We determine profileUserId in loadProfileData
            JButton editProfileButton = new JButton("Edit Profile");
            gbc.gridx = 2; // Position it to the right of the username
            gbc.anchor = GridBagConstraints.EAST;
            topPanel.add(editProfileButton, gbc);

            editProfileButton.addActionListener(e -> {
                // Open the User setup/edit window
                new User(username, loggedInUserId);
            });
        }
        
        mainPanel.add(topPanel, BorderLayout.NORTH);

        // --- CENTER PANEL ---
        JPanel centerPanel = new JPanel(new BorderLayout());
        JTextArea bioArea = new JTextArea("Loading bio...");
        bioArea.setEditable(false);
        bioArea.setLineWrap(true);
        bioArea.setWrapStyleWord(true);
        bioArea.setFont(new Font("Arial", Font.PLAIN, 16));
        bioArea.setFocusable(false);
        bioArea.setBackground(mainPanel.getBackground());
        centerPanel.add(new JScrollPane(bioArea), BorderLayout.NORTH);

        // NEW: Timeline for the user's posts
        timelinePanel = new JPanel();
        timelinePanel.setLayout(new BoxLayout(timelinePanel, BoxLayout.Y_AXIS));
        JScrollPane scrollPane = new JScrollPane(timelinePanel);
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        
        mainPanel.add(centerPanel, BorderLayout.CENTER);


        // --- BOTTOM PANEL ---
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        JButton postsButton = new JButton("Posts");
        JButton bookmarksButton = new JButton("Bookmarks");
        JButton messagesButton = new JButton("Messages");
        postsButton.setEnabled(true);
        bookmarksButton.setEnabled(true); // Enable the new button
        messagesButton.setEnabled(false);
        postsButton.setPreferredSize(new Dimension(150, 40));
        bookmarksButton.setPreferredSize(new Dimension(150, 40)); // Set its size
        messagesButton.setPreferredSize(new Dimension(150, 40));
        bottomPanel.add(postsButton);
        bottomPanel.add(bookmarksButton); // Add the button to the panel
        bottomPanel.add(messagesButton);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        postsButton.addActionListener(e -> {
            new Posts(this.loggedInUserId); 
        });

        bookmarksButton.addActionListener(e -> {
            // This will open our new Bookmarks window
            new Bookmarks(this.loggedInUserId);
        });

        loadProfileData(username, usernameLabel, birthdateLabel, bioArea, profilePicLabel);
        frame.setVisible(true);
    }

    private void loadProfileData(String username, JLabel usernameLabel, JLabel birthdateLabel, JTextArea bioArea, JLabel profilePicLabel) {
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            String sql = "SELECT u.*, ua.id AS auth_id FROM user u JOIN userAuth ua ON u.username = ua.username WHERE u.username = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                this.profileUserId = rs.getInt("auth_id"); // Store the profile user's ID
                bioArea.setText(rs.getString("description"));
                birthdateLabel.setText("Born on: " + rs.getDate("birthdate").toString());
                int followerCount = postService.getFollowerCount(this.profileUserId);
                followersLabel.setText("Followers: " + followerCount);
                Blob imageBlob = rs.getBlob("profilePic");
                if (imageBlob != null) {
                    InputStream is = imageBlob.getBinaryStream();
                    BufferedImage bufferedImage = ImageIO.read(is);
                    Image scaledImage = bufferedImage.getScaledInstance(150, 150, Image.SCALE_SMOOTH);
                    profilePicLabel.setIcon(new ImageIcon(scaledImage));
                } else {
                    profilePicLabel.setText("No Image");
                    profilePicLabel.setHorizontalAlignment(SwingConstants.CENTER);
                }
                loadUserPosts();
            } else {
                 JOptionPane.showMessageDialog(frame, "Could not find profile for user: " + username, "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(frame, "Error loading profile: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

     // --- NEW METHOD TO LOAD THIS USER'S POSTS ---
    
    private void loadUserPosts() {

        System.out.println("[DEBUG] UserProfile: Fetching posts for profileUserId: " + this.profileUserId);

        timelinePanel.removeAll();
        List<Post> userPosts = postService.getPostsByUserId(this.profileUserId);

        if (userPosts.isEmpty()) {
            JLabel emptyLabel = new JLabel("You Didn't posted anything yet.");
            emptyLabel.setFont(new Font("Arial", Font.ITALIC, 16));
            timelinePanel.add(emptyLabel);
        } else {
            for (Post post : userPosts) {
                SinglePostPanel postPanel = new SinglePostPanel(post, loggedInUserId, null);
                timelinePanel.add(postPanel);
                timelinePanel.add(Box.createRigidArea(new Dimension(0, 5)));
            }
        }
        timelinePanel.revalidate();
        timelinePanel.repaint();
    }
}