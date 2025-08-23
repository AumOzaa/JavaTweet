package UIPackage;

import BackendService.PostService;
import DataModelPackage.Post;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.sql.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class UserProfile {

    private JFrame frame;
    private int loggedInUserId;
    private int profileUserId;
    private JPanel timelinePanel;
    private PostService postService;
    private JLabel followersLabel;
    private JPanel topPanel;
    private GridBagConstraints gbc;

    public UserProfile(String username, int loggedInUserId) {
        this.loggedInUserId = loggedInUserId;
        this.postService = new PostService();
        
        frame = new JFrame("Profile: " + username + " - Twitter Clone");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(20, 50, 20, 50));
        frame.add(mainPanel);

        topPanel = new JPanel(new GridBagLayout());
        gbc = new GridBagConstraints();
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
        followersLabel = new JLabel("Followers: 0");
        followersLabel.setForeground(Color.CYAN);
        followersLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        
        followersLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                FollowerListDialog dialog = new FollowerListDialog(frame, username, profileUserId, loggedInUserId);
                dialog.setVisible(true);
            }
        });
        
        statsPanel.add(birthdateLabel);
        statsPanel.add(new JLabel(" | "));
        statsPanel.add(followersLabel);
        gbc.gridx = 1; gbc.gridy = 1;
        topPanel.add(statsPanel, gbc);
        mainPanel.add(topPanel, BorderLayout.NORTH);
        
        JPanel centerPanel = new JPanel(new BorderLayout());
        JTextArea bioArea = new JTextArea("Loading bio...");
        bioArea.setEditable(false);
        bioArea.setLineWrap(true);
        bioArea.setWrapStyleWord(true);
        bioArea.setFont(new Font("Arial", Font.PLAIN, 16));
        bioArea.setFocusable(false);
        bioArea.setBackground(mainPanel.getBackground());
        centerPanel.add(new JScrollPane(bioArea), BorderLayout.NORTH);

        timelinePanel = new JPanel();
        timelinePanel.setLayout(new BoxLayout(timelinePanel, BoxLayout.Y_AXIS));
        JScrollPane scrollPane = new JScrollPane(timelinePanel);
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(centerPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        JButton postsButton = new JButton("Posts");
        JButton bookmarksButton = new JButton("Bookmarks");
        JButton messagesButton = new JButton("Messages");
        postsButton.setEnabled(true);
        bookmarksButton.setEnabled(true);
        messagesButton.setEnabled(true);
        postsButton.setPreferredSize(new Dimension(150, 40));
        bookmarksButton.setPreferredSize(new Dimension(150, 40));
        messagesButton.setPreferredSize(new Dimension(150, 40));
        bottomPanel.add(postsButton);
        bottomPanel.add(bookmarksButton);
        bottomPanel.add(messagesButton);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        postsButton.addActionListener(e -> new Posts(this.loggedInUserId));
        bookmarksButton.addActionListener(e -> new Bookmarks(this.loggedInUserId));
        messagesButton.addActionListener(e -> new Messages(loggedInUserId));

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
                this.profileUserId = rs.getInt("auth_id");
                bioArea.setText(rs.getString("description"));
                birthdateLabel.setText("Born on: " + rs.getDate("birthdate").toString());
                int followerCount = postService.getFollowerCount(this.profileUserId);
                followersLabel.setText("Followers: " + followerCount);
                
                Blob imageBlob = rs.getBlob("profile_pic");
                if (imageBlob != null) {
                    InputStream is = imageBlob.getBinaryStream();
                    BufferedImage bufferedImage = ImageIO.read(is);
                    if (bufferedImage != null) {
                        Image scaledImage = bufferedImage.getScaledInstance(150, 150, Image.SCALE_SMOOTH);
                        profilePicLabel.setIcon(new ImageIcon(scaledImage));
                    } else {
                        profilePicLabel.setText("No Image");
                        profilePicLabel.setHorizontalAlignment(SwingConstants.CENTER);
                    }
                } else {
                    profilePicLabel.setText("No Image");
                    profilePicLabel.setHorizontalAlignment(SwingConstants.CENTER);
                }
                
                if (loggedInUserId == profileUserId) {
                    JButton editProfileButton = new JButton("Edit Profile");
                    gbc.gridx = 2;
                    gbc.anchor = GridBagConstraints.EAST;
                    topPanel.add(editProfileButton, gbc);

                    editProfileButton.addActionListener(e -> new User(username, loggedInUserId));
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
    
    private void loadUserPosts() {
        timelinePanel.removeAll();
        List<Post> userPosts = postService.getUserProfileTimeline(this.profileUserId);

        if (userPosts.isEmpty()) {
            JLabel emptyLabel = new JLabel("This user hasn't posted anything yet.");
            emptyLabel.setFont(new Font("Arial", Font.ITALIC, 16));
            timelinePanel.add(emptyLabel);
        } else {
            for (Post post : userPosts) {
                // The third argument should be null here because we don't need the auto-refresh.
                SinglePostPanel postPanel = new SinglePostPanel(post, loggedInUserId, this::loadUserPosts);
                timelinePanel.add(postPanel);
                timelinePanel.add(Box.createRigidArea(new Dimension(0, 5)));
            }
        }
        timelinePanel.revalidate();
        timelinePanel.repaint();
    
    }
}
