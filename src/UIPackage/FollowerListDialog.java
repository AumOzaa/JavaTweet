package UIPackage;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import javax.swing.*;

import BackendService.*;
import DataModelPackage.*;

public class FollowerListDialog extends JDialog {

    private DefaultListModel<UserSearchResult> listModel;
    private JList<UserSearchResult> followerList;
    private UserService userService;

    public FollowerListDialog(Frame owner, String username, int profileUserId, int loggedInUserId) {
        super(owner, "Followers of @" + username, true);
        this.userService = new UserService();
        
        setSize(400, 500);
        setLocationRelativeTo(owner);

        listModel = new DefaultListModel<>();
        followerList = new JList<>(listModel);
        followerList.setFont(new Font("Arial", Font.PLAIN, 16));

        followerList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    UserSearchResult selectedUser = followerList.getSelectedValue();
                    if (selectedUser != null) {
                        dispose();
                        new UserProfile(selectedUser.getUsername(), loggedInUserId);
                    }
                }
            }
        });

        add(new JScrollPane(followerList));

        List<UserSearchResult> followers = userService.getFollowers(profileUserId);
        for (UserSearchResult follower : followers) {
            listModel.addElement(follower);
        }
    }
}