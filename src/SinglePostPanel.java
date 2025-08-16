import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.text.SimpleDateFormat;

public class SinglePostPanel extends JPanel {
    private Post post;
    private int loggedInUserId;
    private PostService postService;
    private JButton likeButton;
    private JButton commentButton;
    private JButton bookmarkButton;
    private Runnable onBookmarkStateChanged; // Action to run after a change
    private JButton followButton; // Add a follow button
    private MessageService messageService; // Add message service




    public SinglePostPanel(Post post, int loggedInUserId , Runnable onBookmarkStateChanged) {
        // Set the layout and border for the panel
        super(new GridBagLayout()); 
        this.post = post;
        this.loggedInUserId = loggedInUserId;
        this.postService = new PostService();
        this.onBookmarkStateChanged = onBookmarkStateChanged;
        this.messageService = new MessageService(); // Initialize message service
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Color.GRAY), // Bottom border
            new EmptyBorder(10, 10, 10, 10) // Padding
        ));
        // setMaximumSize(new Dimension(Integer.MAX_VALUE, 250)); // Constrain height

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.weightx = 1.0; // Allow components to fill horizontal space
        gbc.anchor = GridBagConstraints.WEST; // Align components to the left

        // --- User and Timestamp Info (Top Row) ---
        JPanel userInfoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        JLabel usernameLabel = new JLabel("@" + post.getUsername());
        usernameLabel.setFont(new Font("Arial", Font.BOLD, 14));
        userInfoPanel.add(usernameLabel);
        if (post.getUserId() != loggedInUserId) {
            followButton = new JButton();
            followButton.setMargin(new Insets(2, 5, 2, 5));
            userInfoPanel.add(Box.createRigidArea(new Dimension(10, 0))); // Spacer
            userInfoPanel.add(followButton);
            
            // Add listener and set initial state
            followButton.addActionListener(e -> handleFollowAction());
            updateFollowButtonState();
        }
        
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy 'at' HH:mm");
        JLabel timestampLabel = new JLabel(" • " + sdf.format(post.getCreatedAt()));
        timestampLabel.setForeground(Color.GRAY);
        userInfoPanel.add(timestampLabel);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        add(userInfoPanel, gbc);

        // --- Post Content (Middle Row) ---
        JTextArea contentArea = new JTextArea(post.getContent());
        contentArea.setWrapStyleWord(true);
        contentArea.setLineWrap(true);
        contentArea.setEditable(false);
        contentArea.setFocusable(false);
        contentArea.setFont(new Font("Arial", Font.PLAIN, 16));
        contentArea.setBorder(new EmptyBorder(5, 0, 10, 0));
        contentArea.setBackground(this.getBackground()); // Match panel background

        gbc.gridy = 1;
        add(contentArea, gbc);

        // --- NEW: LOGIC TO DISPLAY THE POST IMAGE ---
        // We will add this before the action bar
        if (post.getPostImage() != null) {
            JLabel imageLabel = new JLabel();
            // Create an ImageIcon directly from the byte array
            ImageIcon originalIcon = new ImageIcon(post.getPostImage());
            Image originalImage = originalIcon.getImage();

            // Scale the image to a max width, preserving aspect ratio
            int maxWidth = 400;
            int newWidth = Math.min(originalImage.getWidth(null), maxWidth);
            double scaleRatio = (double) newWidth / originalImage.getWidth(null);
            int newHeight = (int) (originalImage.getHeight(null) * scaleRatio);
            
            Image scaledImage = originalImage.getScaledInstance(newWidth, newHeight, Image.SCALE_SMOOTH);
            imageLabel.setIcon(new ImageIcon(scaledImage));
            imageLabel.setBorder(new EmptyBorder(10, 0, 10, 0)); // Add some padding

            gbc.gridy = 2; // Set grid position for the image
            add(imageLabel, gbc);
        }
        // --- END OF NEW LOGIC ---

        // --- Action Bar with Buttons (Bottom Row) ---
        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        likeButton = new JButton(); // Initialize the button
        commentButton = new JButton("Comment (" + post.getCommentCount() + ")");
        bookmarkButton = new JButton("Bookmark");
        bookmarkButton.setEnabled(true); // ENABLED 
        likeButton.addActionListener(e -> handleLikeAction());
        updateLikeButtonState(); 

         // --- THE CHANGE IS HERE ---
        // Add an ActionListener to the comment button
        commentButton.addActionListener(e -> handleCommentAction());
        // --- END OF CHANGE ---
        bookmarkButton.addActionListener(e -> handleBookmarkAction()); // Add listener for bookmark button
        updateBookmarkButtonState(); // Set initial state for bookmark button
        JButton messageButton = new JButton("Message");
        if (post.getUserId() == loggedInUserId) {
            messageButton.setEnabled(false); // Can't message yourself
        }

        messageButton.addActionListener(e -> {
            int conversationId = messageService.findOrCreateConversation(loggedInUserId, post.getUserId());
            if (conversationId != -1) {
                // Open a new dialog window just for this chat
                JDialog chatDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Chat with @" + post.getUsername(), true);
                chatDialog.setSize(400, 500);
                chatDialog.setLocationRelativeTo(null);
                chatDialog.add(new ChatPanel(conversationId, loggedInUserId));
                chatDialog.setVisible(true);
            }
        });


        actionBar.add(likeButton);
        actionBar.add(commentButton);
        actionBar.add(bookmarkButton);
        actionBar.add(messageButton); // Add to the panel


        gbc.gridy = 3;
        add(actionBar, gbc);

        // We will add action listeners to these buttons later
        // commentButton.addActionListener(...)
        
    }

    private void handleLikeAction() {
        // Check the current state by looking at the button's text or a boolean flag
        if (postService.hasUserLikedPost(loggedInUserId, post.getPostId())) {
            // If already liked, then unlike it
            postService.unlikePost(loggedInUserId, post.getPostId());
            post.setLikeCount(post.getLikeCount() - 1); // Decrease count locally
        } else {
            // If not liked, then like it
            postService.likePost(loggedInUserId, post.getPostId());
            post.setLikeCount(post.getLikeCount() + 1); // Increase count locally
        }
        // Refresh the button's appearance
        updateLikeButtonState();
    }

    private void handleCommentAction() {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        CommentDialog dialog = new CommentDialog(owner, post, loggedInUserId);
        dialog.setVisible(true);

        // After the dialog closes, refresh the comment count
        int newCount = postService.getCommentCount(post.getPostId());
        post.setCommentCount(newCount);
        commentButton.setText("Comment (" + newCount + ")");
    }

    // --- NEW METHOD TO UPDATE THE BUTTON'S APPEARANCE ---
    private void updateLikeButtonState() {
        if (postService.hasUserLikedPost(loggedInUserId, post.getPostId())) {
            likeButton.setText("Unlike (" + post.getLikeCount() + ")");
            likeButton.setForeground(Color.CYAN); // Change color to show it's liked
        } else {
            likeButton.setText("Like (" + post.getLikeCount() + ")");
            likeButton.setForeground(null); // Revert to default color
        }
    }

    // --- NEW METHOD TO HANDLE THE BOOKMARK ACTION ---
    private void handleBookmarkAction() {
        if (postService.hasUserBookmarkedPost(loggedInUserId, post.getPostId())) {
            // If already bookmarked, remove it
            postService.removeBookmark(loggedInUserId, post.getPostId());
        } else {
            // If not bookmarked, add it
            postService.addBookmark(loggedInUserId, post.getPostId());
        }
        // Refresh the button's appearance
        updateBookmarkButtonState();

        if (onBookmarkStateChanged != null) {
            onBookmarkStateChanged.run();
        }
    }

    // --- NEW METHOD TO UPDATE THE BOOKMARK BUTTON'S APPEARANCE ---
    private void updateBookmarkButtonState() {
        if (postService.hasUserBookmarkedPost(loggedInUserId, post.getPostId())) {
            bookmarkButton.setText("Bookmarked");

            bookmarkButton.setForeground(Color.YELLOW);
        } else {
            bookmarkButton.setText("Bookmark");
            bookmarkButton.setForeground(null); // Revert to default color
        }
    }

    // --- NEW HELPER METHODS FOR THE FOLLOW BUTTON ---
    private void handleFollowAction() {
        if (postService.isFollowing(loggedInUserId, post.getUserId())) {
            postService.unfollowUser(loggedInUserId, post.getUserId());
        } else {
            postService.followUser(loggedInUserId, post.getUserId());
        }
        updateFollowButtonState();
    }
    
    private void updateFollowButtonState() {
        if (postService.isFollowing(loggedInUserId, post.getUserId())) {
            followButton.setText("Following");
            followButton.setForeground(Color.GRAY);
        } else {
            followButton.setText("Follow");
            followButton.setForeground(Color.CYAN);
        }
    }
}