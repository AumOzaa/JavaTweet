import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.*;

public class User {

    private JFrame frame;
    private JTextField usernameField;
    private JTextArea descriptionArea;
    private JFormattedTextField birthDateField;
    private JLabel profilePicLabel;
    private File selectedProfilePicFile = null;

    public User(String username) {
        frame = new JFrame("Profile Setup");
        frame.setSize(400, 500);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new GridLayout(6, 1));

        JLabel welcomeLabel = new JLabel("Welcome, " + username + "! Set up your profile.");
        frame.add(welcomeLabel);

        descriptionArea = new JTextArea(3, 20);
        frame.add(new JLabel("Description:"));
        frame.add(new JScrollPane(descriptionArea));

        birthDateField = new JFormattedTextField(new SimpleDateFormat("yyyy-MM-dd"));
        birthDateField.setValue(new Date());
        frame.add(new JLabel("Birthdate (yyyy-MM-dd):"));
        frame.add(birthDateField);

        JButton uploadButton = new JButton("Upload Profile Picture");
        uploadButton.addActionListener(e -> chooseProfilePicture());
        frame.add(uploadButton);

        profilePicLabel = new JLabel("No Image Selected");
        frame.add(profilePicLabel);

        JButton saveButton = new JButton("Save Profile");
        saveButton.addActionListener(e -> saveProfileToDatabase(username));
        frame.add(saveButton);

        frame.setVisible(true);
    }

    private void chooseProfilePicture() {
        JFileChooser fileChooser = new JFileChooser();
        FileNameExtensionFilter filter = new FileNameExtensionFilter("Image Files", "jpg", "png", "jpeg", "gif");
        fileChooser.setFileFilter(filter);
        int result = fileChooser.showOpenDialog(null);
        if (result == JFileChooser.APPROVE_OPTION) {
            selectedProfilePicFile = fileChooser.getSelectedFile();
            profilePicLabel.setText(selectedProfilePicFile.getName());
        }
    }

    private void saveProfileToDatabase(String username) {
        String description = descriptionArea.getText();
        String birthdate = birthDateField.getText();

        try {
            Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
            String query = "INSERT INTO user (username, description, birthdate, profilepic) VALUES (?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, username);
            stmt.setString(2, description);
            stmt.setString(3, birthdate);

            if (selectedProfilePicFile != null) {
                FileInputStream fis = new FileInputStream(selectedProfilePicFile);
                stmt.setBinaryStream(4, fis, (int) selectedProfilePicFile.length());
            } else {
                stmt.setNull(4, Types.BLOB);
            }

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                JOptionPane.showMessageDialog(frame, "Profile saved successfully!");
                frame.dispose(); // Close this window and move to profile preview later
            } else {
                JOptionPane.showMessageDialog(frame, "Failed to save profile.");
            }

            stmt.close();
            conn.close();

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(frame, "Database error: " + e.getMessage());
        }
    }
}