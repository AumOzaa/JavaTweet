import java.awt.*;
import java.text.SimpleDateFormat;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class SinglePostPanel extends JPanel {

    private Post post;
    private int loggedInUserId;
    private PostService postService;
    private JButton likeButton;
    private JButton commentButton;
    private JButton bookmarkButton;
    private Runnable onBookmarkStateChanged;
    private JButton followButton;
    private MessageService messageService;

    public SinglePostPanel(Post post, int loggedInUserId, Runnable onBookmarkStateChanged) {
        super(new GridBagLayout());
        this.post = post;
        this.loggedInUserId = loggedInUserId;
        this.postService = new PostService();
        this.onBookmarkStateChanged = onBookmarkStateChanged;
        this.messageService = new MessageService();

        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Color.GRAY),
            new EmptyBorder(10, 10, 10, 10)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.weightx = 1.0;
        gbc.anchor = GridBagConstraints.WEST;

        JPanel userInfoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        ClickableUsernameLabel usernameLabel = new ClickableUsernameLabel(
            post.getUsername(), 
            post.getUserId(), 
            loggedInUserId
        );        
        usernameLabel.setFont(new Font("Arial", Font.BOLD, 14));
        userInfoPanel.add(usernameLabel);
        
        if (post.getUserId() != loggedInUserId) {
            followButton = new JButton();
            followButton.setMargin(new Insets(2, 5, 2, 5));
            userInfoPanel.add(Box.createRigidArea(new Dimension(10, 0)));
            userInfoPanel.add(followButton);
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

        JTextArea contentArea = new JTextArea(post.getContent());
        contentArea.setWrapStyleWord(true);
        contentArea.setLineWrap(true);
        contentArea.setEditable(false);
        contentArea.setFocusable(false);
        contentArea.setFont(new Font("Arial", Font.PLAIN, 16));
        contentArea.setBorder(new EmptyBorder(5, 0, 10, 0));
        contentArea.setBackground(this.getBackground());

        gbc.gridy = 1;
        add(contentArea, gbc);

        if (post.getPostImage() != null) {
            JLabel imageLabel = new JLabel();
            ImageIcon originalIcon = new ImageIcon(post.getPostImage());
            Image originalImage = originalIcon.getImage();

            int maxWidth = 400;
            int newWidth = Math.min(originalImage.getWidth(null), maxWidth);
            double scaleRatio = (double) newWidth / originalImage.getWidth(null);
            int newHeight = (int) (originalImage.getHeight(null) * scaleRatio);
            
            Image scaledImage = originalImage.getScaledInstance(newWidth, newHeight, Image.SCALE_SMOOTH);
            imageLabel.setIcon(new ImageIcon(scaledImage));
            imageLabel.setBorder(new EmptyBorder(10, 0, 10, 0));

            gbc.gridy = 2;
            add(imageLabel, gbc);
        }

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        likeButton = new JButton();
        commentButton = new JButton("Comment (" + post.getCommentCount() + ")");
        bookmarkButton = new JButton("Bookmark");
        bookmarkButton.setEnabled(true);
        
        likeButton.addActionListener(e -> handleLikeAction());
        commentButton.addActionListener(e -> handleCommentAction());
        bookmarkButton.addActionListener(e -> handleBookmarkAction());

        updateLikeButtonState(); 
        updateBookmarkButtonState();
        
        JButton messageButton = new JButton("Message");
        if (post.getUserId() == loggedInUserId) {
            messageButton.setEnabled(false);
        }

        messageButton.addActionListener(e -> {
            int conversationId = messageService.findOrCreateConversation(loggedInUserId, post.getUserId());
            if (conversationId != -1) {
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
        actionBar.add(messageButton);

        gbc.gridy = 3;
        add(actionBar, gbc);
    }

    private void handleLikeAction() {
        if (postService.hasUserLikedPost(loggedInUserId, post.getPostId())) {
            postService.unlikePost(loggedInUserId, post.getPostId());
            post.setLikeCount(post.getLikeCount() - 1);
        } else {
            postService.likePost(loggedInUserId, post.getPostId());
            post.setLikeCount(post.getLikeCount() + 1);
        }
        updateLikeButtonState();
    }

    private void handleCommentAction() {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        CommentDialog dialog = new CommentDialog(owner, post, loggedInUserId);
        dialog.setVisible(true);

        int newCount = postService.getCommentCount(post.getPostId());
        post.setCommentCount(newCount);
        commentButton.setText("Comment (" + newCount + ")");
    }

    private void updateLikeButtonState() {
        if (postService.hasUserLikedPost(loggedInUserId, post.getPostId())) {
            likeButton.setText("Unlike (" + post.getLikeCount() + ")");
            likeButton.setForeground(Color.CYAN);
        } else {
            likeButton.setText("Like (" + post.getLikeCount() + ")");
            likeButton.setForeground(null);
        }
    }

    private void handleBookmarkAction() {
        if (postService.hasUserBookmarkedPost(loggedInUserId, post.getPostId())) {
            postService.removeBookmark(loggedInUserId, post.getPostId());
        } else {
            postService.addBookmark(loggedInUserId, post.getPostId());
        }
        updateBookmarkButtonState();

        if (onBookmarkStateChanged != null) {
            onBookmarkStateChanged.run();
        }
    }

    private void updateBookmarkButtonState() {
        if (postService.hasUserBookmarkedPost(loggedInUserId, post.getPostId())) {
            bookmarkButton.setText("Bookmarked");
            bookmarkButton.setForeground(Color.YELLOW);
        } else {
            bookmarkButton.setText("Bookmark");
            bookmarkButton.setForeground(null);
        }
    }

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