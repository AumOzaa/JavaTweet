class CommentNode {
    Comment comment;
    CommentNode next;

    public CommentNode(Comment comment) {
        this.comment = comment;
        this.next = null;
    }

}
public class CommentLinkedList {

    private CommentNode head;

    public void addComment(Comment comment) {
        CommentNode newNode = new CommentNode(comment);
        if (head == null) {
            head = newNode;
        } else {
            CommentNode current = head;
            while (current.next != null) {
                current = current.next;
            }
            current.next = newNode;
        }
    }

    public void printComments() {
        CommentNode current = head;
        while (current != null) {
            System.out.print(" --->" + current.comment);
            current = current.next;
        }
    }
}
