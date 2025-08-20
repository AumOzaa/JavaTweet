package UIPackage;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

public class ClickableUsernameLabel extends JLabel {

    public ClickableUsernameLabel(String username, int userId, int loggedInUserId) {
        super("<html><u>@" + username + "</u></html>");
        setForeground(Color.CYAN);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                Window parentWindow = SwingUtilities.getWindowAncestor(ClickableUsernameLabel.this);
                if (parentWindow != null) {
                    parentWindow.dispose();
                }
                new UserProfile(username, loggedInUserId);
            }
        });
    }
}