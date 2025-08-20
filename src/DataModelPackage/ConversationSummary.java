package DataModelPackage;
public class ConversationSummary {
    private int conversationId;
    private String participantNames;

    public ConversationSummary(int conversationId, String participantNames) {
        this.conversationId = conversationId;
        this.participantNames = participantNames;
    }

    public int getConversationId() {
        return conversationId;
    }

    public String getParticipantNames() {
        return participantNames;
    }

    @Override
    public String toString() {
        return participantNames;
    }
}