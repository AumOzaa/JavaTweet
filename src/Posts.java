import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.awt.event.AdjustmentEvent;
import java.awt.event.AdjustmentListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;


public class Posts {

    private JFrame frame;
    private JPanel timelinePanel;
    private int loggedInUserId;
    private PostService postService;
    private UserService userService;
    private JTextField searchField;
    private JPopupMenu searchResultsPopup;
    private JList<UserSearchResult> searchResultsList;
    private DefaultListModel<UserSearchResult> listModel;
    private Timer searchTimer;    private Timestamp currentCursor = null;
    private boolean isLoading = false;
    private final int BATCH_SIZE = 10; // Load 10 posts at a time
    private String activeFeedType = "For You"; // Default to "For You"
    private JButton forYouButton;
    private JButton followingButton;

    public Posts(int loggedInUserId) {
        this.loggedInUserId = loggedInUserId;
        this.postService = new PostService();
        this.userService = new UserService();

        frame = new JFrame("Home - Twitter Clone");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // This is now the main window
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);

        // --- Main Container with a BorderLayout ---
        JPanel mainPanel = new JPanel(new BorderLayout());
        frame.add(mainPanel);

        // --- NEW: Navigation Sidebar (West) ---
        JPanel navPanel = new JPanel();
        navPanel.setLayout(new GridBagLayout());
        navPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridwidth = GridBagConstraints.REMAINDER;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;

        // Add Navigation Buttons
        JButton homeButton = new JButton("Home");
        JButton profileButton = new JButton("Profile");
        JButton bookmarksButton = new JButton("Bookmarks");
        JButton messagesButton = new JButton("Messages");
        messagesButton.setEnabled(true);
        JButton createPostButton = new JButton("Create Post");
        createPostButton.setFont(new Font("Arial", Font.BOLD, 16));

        // Add buttons to the sidebar
        gbc.insets = new Insets(0, 0, 0, 0);
        navPanel.add(homeButton, gbc);
        navPanel.add(Box.createRigidArea(new Dimension(0, 10)), gbc);
        navPanel.add(profileButton, gbc);
        navPanel.add(Box.createRigidArea(new Dimension(0, 10)), gbc);
        navPanel.add(bookmarksButton, gbc);
        navPanel.add(Box.createRigidArea(new Dimension(0, 10)), gbc);
        navPanel.add(messagesButton, gbc);

        // Add a flexible spacer to push the create post button to the bottom
        gbc.weighty = 1.0;
        navPanel.add(Box.createVerticalGlue(), gbc);
        gbc.weighty = 0;
        
        navPanel.add(createPostButton, gbc);

        mainPanel.add(navPanel, BorderLayout.WEST);

        // --- Feed Panel (Center) ---
        JPanel feedPanel = new JPanel(new BorderLayout());
        JPanel headerContainer = new JPanel();
        headerContainer.setLayout(new BoxLayout(headerContainer, BoxLayout.Y_AXIS));
        JPanel feedHeaderPanel = new JPanel(new GridLayout(1, 2));
        forYouButton = new JButton("For You");
        followingButton = new JButton("Following");
        Font tabFont = new Font("Arial", Font.BOLD, 16);
        forYouButton.setFont(tabFont);
        followingButton.setFont(tabFont);
        forYouButton.setFocusPainted(false);
        followingButton.setFocusPainted(false);
        feedHeaderPanel.add(forYouButton);
        feedHeaderPanel.add(followingButton);
        headerContainer.add(feedHeaderPanel);

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        searchPanel.setBorder(new EmptyBorder(10, 0, 10, 0));
        searchField = new JTextField();
        searchField.setPreferredSize(new Dimension(450, 40));
        searchField.setFont(new Font("Arial", Font.PLAIN, 16));
        searchPanel.add(searchField);
        headerContainer.add(searchPanel);
        feedPanel.add(headerContainer, BorderLayout.NORTH);



        timelinePanel = new JPanel();
        timelinePanel.setLayout(new BoxLayout(timelinePanel, BoxLayout.Y_AXIS));
        JScrollPane scrollPane = new JScrollPane(timelinePanel);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        feedPanel.add(scrollPane, BorderLayout.CENTER);
        // --- NEW: Add a listener to the scrollbar ---
        scrollPane.getVerticalScrollBar().addAdjustmentListener(new AdjustmentListener() {
            public void adjustmentValueChanged(AdjustmentEvent e) {
                // Check if the user has scrolled to the bottom
                JScrollBar scrollBar = (JScrollBar) e.getSource();
                int value = scrollBar.getValue();
                int extent = scrollBar.getModel().getExtent();
                int maximum = scrollBar.getModel().getMaximum();

                if (value + extent >= maximum - 50) { // Trigger slightly before the end
                    loadMorePosts();
                }
            }
        });
        mainPanel.add(feedPanel, BorderLayout.CENTER);

        
        // --- Add Action Listeners for Navigation ---
        homeButton.addActionListener(e -> loadInitialPosts()); // Home just reloads the feed
        
        profileButton.addActionListener(e -> {
            // We need to get the username for the logged-in user to open their profile
            String username = getUsernameForId(loggedInUserId);
            if (username != null) {
                new UserProfile(username, loggedInUserId);
            }
        });

        bookmarksButton.addActionListener(e -> new Bookmarks(loggedInUserId));
        createPostButton.addActionListener(e -> showCreatePostDialog());
        messagesButton.addActionListener(e -> new Messages(loggedInUserId));
        forYouButton.addActionListener(e -> {
            activeFeedType = "For You";
            updateTabStyles();
            loadInitialPosts();
        });

        followingButton.addActionListener(e -> {
            activeFeedType = "Following";
            updateTabStyles();
            loadInitialPosts();
        });
        setupSearchFunctionality();
        updateTabStyles(); // Set the initial style
        loadInitialPosts(); 
        frame.setVisible(true);
    }

    private void loadMorePosts() {
        // Prevent multiple loads at the same time
        if (isLoading || currentCursor == null && timelinePanel.getComponentCount() > 0) {
            return;
        }
        isLoading = true;

        // Use SwingWorker to fetch data in the background without freezing the UI
        SwingWorker<Map<String, Object>, Void> worker = new SwingWorker<>() {
            @Override
            protected Map<String, Object> doInBackground() throws Exception {
                // --- THIS LOGIC WILL BE UPDATED NEXT ---
                // For now, both tabs will show the "Following" feed.
                if (activeFeedType.equals("For You")) {
                    return postService.getForYouFeed(loggedInUserId, currentCursor, BATCH_SIZE);
                } else { // "Following"
                    return postService.getTimelinePosts(loggedInUserId, currentCursor, BATCH_SIZE);
                }
            }

            @Override
            protected void done() {
                try {
                    Map<String, Object> result = get();
                    List<Post> newPosts = (List<Post>) result.get("posts");
                    
                    for (Post post : newPosts) {
                        SinglePostPanel postPanel = new SinglePostPanel(post, loggedInUserId, null);
                        timelinePanel.add(postPanel);
                        timelinePanel.add(Box.createRigidArea(new Dimension(0, 5))); 
                    }

                    // Update the cursor for the next fetch
                    currentCursor = (Timestamp) result.get("nextCursor");

                    timelinePanel.revalidate();
                    timelinePanel.repaint();
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    isLoading = false; // Allow the next load
                }
            }
        };
        worker.execute();
    }

    // --- NEW HELPER METHOD to get username from ID ---
    private String getUsernameForId(int userId) {
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            String sql = "SELECT username FROM userAuth WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getString("username");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private void loadInitialPosts() {
        // This is now the one and only method to start/refresh the feed
        timelinePanel.removeAll();
        currentCursor = null; 
        timelinePanel.revalidate(); // Repaint after removing to show a blank slate
        timelinePanel.repaint();
        loadMorePosts();
    }
    
    private void showCreatePostDialog() {
        JDialog dialog = new JDialog(frame, "Create a new post", true); // Modal dialog
        dialog.setSize(500, 350);
        dialog.setLocationRelativeTo(frame); 
        
        final File[] selectedImageFile = {null};

        
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JTextArea postContentArea = new JTextArea("What's happening?");
        postContentArea.setLineWrap(true);
        postContentArea.setWrapStyleWord(true);
        panel.add(new JScrollPane(postContentArea), BorderLayout.CENTER);

         // --- Bottom Panel for Buttons ---
         JPanel bottomPanel = new JPanel(new BorderLayout(10, 0));

          // Sub-panel for image button and label
        JPanel imageActionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addImageButton = new JButton("Add Image");
        JLabel selectedImageLabel = new JLabel("No image selected.");
        imageActionPanel.add(addImageButton);
        imageActionPanel.add(selectedImageLabel);

        // Submit button
        JButton submitButton = new JButton("Post");
        
        bottomPanel.add(imageActionPanel, BorderLayout.CENTER);
        bottomPanel.add(submitButton, BorderLayout.EAST);
        
        panel.add(bottomPanel, BorderLayout.SOUTH);
        
         // --- Action Listeners ---
        addImageButton.addActionListener(e -> {
            JFileChooser fileChooser = new JFileChooser();
            FileNameExtensionFilter filter = new FileNameExtensionFilter("Image Files", "jpg", "png", "jpeg", "gif");
            fileChooser.setFileFilter(filter);
            int result = fileChooser.showOpenDialog(dialog);
            if (result == JFileChooser.APPROVE_OPTION) {
                selectedImageFile[0] = fileChooser.getSelectedFile();
                selectedImageLabel.setText(selectedImageFile[0].getName());
            }
        });
        
        submitButton.addActionListener(e -> {
            String content = postContentArea.getText();
            // Allow empty text if an image is selected
            if (content.trim().isEmpty() && selectedImageFile[0] == null) {
                JOptionPane.showMessageDialog(dialog, "Post cannot be empty.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // Call the updated createPost method
            boolean success = postService.createPost(loggedInUserId, content, selectedImageFile[0]);
            
            if (success) {
                dialog.dispose();
                loadInitialPosts();
            } else {
                JOptionPane.showMessageDialog(dialog, "Failed to create post.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }

    // --- NEW HELPER METHOD TO STYLE THE ACTIVE TAB ---
    private void updateTabStyles() {
        // Reset both borders
        forYouButton.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        followingButton.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        
        // Highlight the active one
        if (activeFeedType.equals("For You")) {
            forYouButton.setBorder(BorderFactory.createMatteBorder(0, 0, 3, 0, Color.CYAN));
        } else {
            followingButton.setBorder(BorderFactory.createMatteBorder(0, 0, 3, 0, Color.CYAN));
        }
    }

    // --- NEW: Method to set up all the search logic ---
    private void setupSearchFunctionality() {
        listModel = new DefaultListModel<>();
        searchResultsList = new JList<>(listModel);
        searchResultsPopup = new JPopupMenu();
        searchResultsPopup.add(new JScrollPane(searchResultsList));

        // This timer waits for the user to stop typing before searching
        searchTimer = new Timer(300, e -> performSearch());
        searchTimer.setRepeats(false);

        String placeholder = "Search Users...";
        searchField.setText(placeholder);
        searchField.setForeground(Color.GRAY);

        searchField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (searchField.getText().equals(placeholder)) {
                    searchField.setText("");
                    searchField.setForeground(Color.WHITE); // Or your theme's default text color
                }
            }
            @Override
            public void focusLost(FocusEvent e) {
                if (searchField.getText().isEmpty()) {
                    searchField.setForeground(Color.GRAY);
                    searchField.setText(placeholder);
                }
            }
        });

        // Listen for changes in the search text field
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void changedUpdate(DocumentEvent e) { searchTimer.restart(); }
            public void removeUpdate(DocumentEvent e) { searchTimer.restart(); }
            public void insertUpdate(DocumentEvent e) { searchTimer.restart(); }
        });
        
        // Listen for clicks on the search results list
        searchResultsList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1) {
                    UserSearchResult selectedUser = searchResultsList.getSelectedValue();
                    if (selectedUser != null) {
                        // Open the selected user's profile
                        new UserProfile(selectedUser.getUsername(), loggedInUserId);
                        searchResultsPopup.setVisible(false);
                        searchField.setText("Search Users...");
                    }
                }
            }
        });
    }

    // --- NEW: Method that is triggered by the timer ---
    private void performSearch() {
        String query = searchField.getText();
        if (query.isEmpty() || query.equals("Search Users...")) {
            searchResultsPopup.setVisible(false);
            return;
        }

        // Use SwingWorker to search in the background
        SwingWorker<List<UserSearchResult>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<UserSearchResult> doInBackground() throws Exception {
                return userService.searchUsers(query, loggedInUserId, 7); // Limit to 7 results
            }

            @Override
            protected void done() {
                try {
                    listModel.clear();
                    List<UserSearchResult> results = get();
                    if (!results.isEmpty()) {
                        for (UserSearchResult result : results) {
                            listModel.addElement(result);
                        }
                        // Show the popup below the search field
                        searchResultsPopup.show(searchField, 0, searchField.getHeight());
                        searchResultsPopup.setPopupSize(searchField.getWidth(), Math.min(results.size() * 30, 200));
                    } else {
                        searchResultsPopup.setVisible(false);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    searchResultsPopup.setVisible(false);
                }
            }
        };
        worker.execute();
    }
}