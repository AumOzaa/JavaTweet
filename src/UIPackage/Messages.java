package UIPackage;
import java.awt.*;
import java.util.List;
import javax.swing.*;

import BackendService.*;
import DataModelPackage.*;

public class Messages {

    private JFrame frame;
    private JList<ConversationSummary> conversationList;
    private DefaultListModel<ConversationSummary> listModel;
    private JSplitPane splitPane;
    private int loggedInUserId;
    private MessageService messageService;

    public Messages(int loggedInUserId) {
        this.loggedInUserId = loggedInUserId;
        this.messageService = new MessageService();

        frame = new JFrame("Messages - Twitter Clone");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(1000, 800);
        frame.setLocationRelativeTo(null);

        splitPane = new JSplitPane();
        frame.add(splitPane);

        listModel = new DefaultListModel<>();
        conversationList = new JList<>(listModel);
        conversationList.setFont(new Font("Arial", Font.BOLD, 16));
        JScrollPane conversationScrollPane = new JScrollPane(conversationList);
        conversationScrollPane.setMinimumSize(new Dimension(250, 100));
        splitPane.setLeftComponent(conversationScrollPane);

        showPlaceholderPanel();

        conversationList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                ConversationSummary selected = conversationList.getSelectedValue();
                if (selected != null) {
                    openChatPanel(selected.getConversationId());
                }
            }
        });

        loadConversations();
        frame.setVisible(true);
    }

    private void loadConversations() {
        listModel.clear();
        List<ConversationSummary> conversations = messageService.getConversationsForUser(loggedInUserId);
        if (conversations.isEmpty()) {
            listModel.addElement(new ConversationSummary(-1, "No conversations yet."));
        } else {
            for (ConversationSummary cs : conversations) {
                listModel.addElement(cs);
            }
        }
    }

    private void openChatPanel(int conversationId) {
        if (conversationId == -1) return;
        ChatPanel chatPanel = new ChatPanel(conversationId, loggedInUserId);
        splitPane.setRightComponent(chatPanel);
    }

    private void showPlaceholderPanel() {
        JPanel placeholderPanel = new JPanel(new BorderLayout());
        JLabel placeholder = new JLabel("Select a conversation to start chatting.");
        placeholder.setHorizontalAlignment(SwingConstants.CENTER);
        placeholderPanel.add(placeholder, BorderLayout.CENTER);
        splitPane.setRightComponent(placeholderPanel);
    }
}