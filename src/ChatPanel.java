import javax.swing.*;
import java.awt.*;
import java.util.List;

public class ChatPanel extends JPanel {
    private int conversationId;
    private int loggedInUserId;
    private MessageService messageService;
    private JTextArea chatArea;
    private JTextField messageField;

    public ChatPanel(int conversationId, int loggedInUserId) {
        this.conversationId = conversationId;
        this.loggedInUserId = loggedInUserId;
        this.messageService = new MessageService();

        setLayout(new BorderLayout());

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setFont(new Font("Arial", Font.PLAIN, 20));
        add(new JScrollPane(chatArea), BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        messageField = new JTextField();
        messageField.setFont(new Font("Arial", Font.PLAIN, 20));
        JButton sendButton = new JButton("Send");
        bottomPanel.add(messageField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);
        add(bottomPanel, BorderLayout.SOUTH);
        
        sendButton.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage()); // Allow sending with Enter key

        loadMessages();
    }

    private void loadMessages() {
        List<String> messages = messageService.getMessagesForConversation(conversationId);
        chatArea.setText(""); // Clear previous messages
        for (String msg : messages) {
            chatArea.append(msg + "\n");
        }
    }

    private void sendMessage() {
        String content = messageField.getText();
        if (!content.trim().isEmpty()) {
            boolean success = messageService.sendMessage(conversationId, loggedInUserId, content);
            if (success) {
                messageField.setText("");
                loadMessages(); // Refresh the chat
            } else {
                JOptionPane.showMessageDialog(this, "Failed to send message.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}