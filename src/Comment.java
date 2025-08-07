public class Comment {
    String content;

    public Comment(String content) {
        this.content = content;
    }

    public String getText() {
        return content;
    }

    @Override
    public String toString() {
        return content;
    }
}
