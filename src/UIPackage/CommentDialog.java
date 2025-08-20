package UIPackage;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import BackendService.*;
import DataModelPackage.*;

public class CommentDialog extends JDialog {

    private JPanel commentsPanel;
    private PostService postService;
    private Post post;
    private int loggedInUserId;

    public CommentDialog(Frame owner, Post post, int loggedInUserId) {
        super(owner, "Comments on @" + post.getUsername() + "'s post", true);
        this.post = post;
        this.loggedInUserId = loggedInUserId;
        this.postService = new PostService();

        setSize(500, 600);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));

        commentsPanel = new JPanel();
        commentsPanel.setLayout(new BoxLayout(commentsPanel, BoxLayout.Y_AXIS));
        JScrollPane scrollPane = new JScrollPane(commentsPanel);
        add(scrollPane, BorderLayout.CENTER);

        JPanel newCommentPanel = new JPanel(new BorderLayout(5, 5));
        newCommentPanel.setBorder(new EmptyBorder(5, 5, 5, 5));
        
        JTextField commentField = new JTextField();
        JButton submitButton = new JButton("Submit");
        newCommentPanel.add(commentField, BorderLayout.CENTER);
        newCommentPanel.add(submitButton, BorderLayout.EAST);
        add(newCommentPanel, BorderLayout.SOUTH);

        submitButton.addActionListener(e -> {
            String content = commentField.getText();
            if (content.trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Comment cannot be empty.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            boolean success = postService.addComment(loggedInUserId, post.getPostId(), content);
            if (success) {
                commentField.setText("");
                loadComments();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to post comment.", "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        loadComments();
    }

    private void loadComments() {
        commentsPanel.removeAll();
        
        List<Comment> comments = postService.getCommentsForPost(post.getPostId());
        
        for (Comment comment : comments) {
            JPanel singleCommentPanel = new JPanel();
            singleCommentPanel.setLayout(new BorderLayout());
            singleCommentPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.DARK_GRAY));
            singleCommentPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

            ClickableUsernameLabel userLabel = new ClickableUsernameLabel(
                comment.getUsername(),
                comment.getUserId(),
                loggedInUserId
            );
            userLabel.setFont(new Font("Arial", Font.BOLD, 12));
            
            JTextArea contentArea = new JTextArea(comment.getContent());
            contentArea.setLineWrap(true);
            contentArea.setWrapStyleWord(true);
            contentArea.setEditable(false);
            contentArea.setBackground(getBackground());
            contentArea.setBorder(new EmptyBorder(0, 10, 0, 0));

            singleCommentPanel.add(userLabel, BorderLayout.NORTH);
            singleCommentPanel.add(contentArea, BorderLayout.CENTER);

            commentsPanel.add(singleCommentPanel);
        }
        
        commentsPanel.revalidate();
        commentsPanel.repaint();
    }
}