public class ConversationSummary {
    private int conversationId;
    private String participantNames; // e.g., "@jatin" or "@anish, @khushi"

    public ConversationSummary(int conversationId, String participantNames) {
        this.conversationId = conversationId;
        this.participantNames = participantNames;
    }

    public int getConversationId() { return conversationId; }
    public String getParticipantNames() { return participantNames; }

    // This is what the JList will display for each item
    @Override
    public String toString() {
        return participantNames;
    }
}