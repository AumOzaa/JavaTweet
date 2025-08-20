package UIPackage;
import java.awt.*;
import java.io.*;
import java.sql.*;
import java.text.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.Date;
import java.util.Properties;
import javax.swing.*;
import javax.swing.JFormattedTextField.AbstractFormatter;
import javax.swing.filechooser.FileNameExtensionFilter;
import org.jdatepicker.impl.*;

import BackendService.*;
import DataModelPackage.*;

public class User {

    private JFrame frame;
    private JTextArea descriptionArea;
    private JDatePickerImpl datePicker;
    private JLabel profilePicLabel;
    private File selectedProfilePicFile = null;
    private int loggedInUserId;
    private UserService userService;

    public User(String username, int loggedInUserId) {
        this.loggedInUserId = loggedInUserId;
        this.userService = new UserService();

        frame = new JFrame("Profile Setup - Twitter Clone");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.setLayout(new GridBagLayout());
        
        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        frame.add(formPanel, new GridBagConstraints());
        
        JLabel titleLabel = new JLabel("Set Up Your Profile");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 48));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        formPanel.add(titleLabel, gbc);

        gbc.gridy++;
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.EAST;
        formPanel.add(new JLabel("Bio/Description:"), gbc);
        
        gbc.gridx = 1;
        gbc.anchor = GridBagConstraints.WEST;
        descriptionArea = new JTextArea(4, 25);
        formPanel.add(new JScrollPane(descriptionArea), gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.anchor = GridBagConstraints.EAST;
        formPanel.add(new JLabel("Birthdate:"), gbc);

        gbc.gridx = 1;
        gbc.anchor = GridBagConstraints.WEST;
        UtilDateModel model = new UtilDateModel();
        model.setSelected(true);
        Properties p = new Properties();
        p.put("text.today", "Today");
        p.put("text.month", "Month");
        p.put("text.year", "Year");
        JDatePanelImpl datePanel = new JDatePanelImpl(model, p);
        datePicker = new JDatePickerImpl(datePanel, new DateLabelFormatter());
        formPanel.add(datePicker, gbc);
        
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        JButton uploadButton = new JButton("Upload Profile Picture");
        formPanel.add(uploadButton, gbc);

        gbc.gridy++;
        profilePicLabel = new JLabel("No Image Selected");
        formPanel.add(profilePicLabel, gbc);

        gbc.gridy++;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        JButton saveButton = new JButton("Save Profile");
        saveButton.setPreferredSize(new Dimension(120, 40));
        formPanel.add(saveButton, gbc);

        populateFormWithExistingData();

        uploadButton.addActionListener(e -> chooseProfilePicture());
        saveButton.addActionListener(e -> saveProfileToDatabase(username));

        frame.setVisible(true);
    }

    private void chooseProfilePicture() {
        JFileChooser fileChooser = new JFileChooser();
        FileNameExtensionFilter filter = new FileNameExtensionFilter("Image Files", "jpg", "png", "jpeg", "gif");
        fileChooser.setFileFilter(filter);
        int result = fileChooser.showOpenDialog(frame);
        if (result == JFileChooser.APPROVE_OPTION) {
            selectedProfilePicFile = fileChooser.getSelectedFile();
            profilePicLabel.setText("Selected: " + selectedProfilePicFile.getName());
        }
    }

    private void saveProfileToDatabase(String username) {
        String description = descriptionArea.getText();
        Date selectedDate = (Date) datePicker.getModel().getValue();

        if (description.trim().isEmpty() || selectedDate == null) {
            JOptionPane.showMessageDialog(frame, "Bio and birthdate are required.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        String query;
        FileInputStream fis = null; 
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "")) {
            String checkUserSql = "SELECT username FROM user WHERE username = ?";
            PreparedStatement checkStmt = conn.prepareStatement(checkUserSql);
            checkStmt.setString(1, username);
            ResultSet rs = checkStmt.executeQuery();

            boolean userExists = rs.next();
            rs.close();
            checkStmt.close();

            if (userExists) {
                if (selectedProfilePicFile != null) {
                    query = "UPDATE user SET description = ?, birthdate = ?, profilePic = ? WHERE username = ?";
                } else {
                    query = "UPDATE user SET description = ?, birthdate = ? WHERE username = ?";
                }
            } else {
                query = "INSERT INTO user (description, birthdate, profilePic, username) VALUES (?, ?, ?, ?)";
            }
            
            PreparedStatement finalStmt = conn.prepareStatement(query);
            
            if (userExists) {
                finalStmt.setString(1, description);
                finalStmt.setDate(2, new java.sql.Date(selectedDate.getTime()));
                if (selectedProfilePicFile != null) {
                    fis = new FileInputStream(selectedProfilePicFile);
                    finalStmt.setBinaryStream(3, fis, (int) selectedProfilePicFile.length());
                    finalStmt.setString(4, username);
                } else {
                    finalStmt.setString(3, username);
                }
            } else {
                finalStmt.setString(1, description);
                finalStmt.setDate(2, new java.sql.Date(selectedDate.getTime()));
                if (selectedProfilePicFile != null) {
                    fis = new FileInputStream(selectedProfilePicFile);
                    finalStmt.setBinaryStream(3, fis, (int) selectedProfilePicFile.length());
                } else {
                    finalStmt.setNull(3, Types.BLOB);
                }
                finalStmt.setString(4, username);
            }
            
            int rows = finalStmt.executeUpdate();
            
            if (rows > 0) {
                JOptionPane.showMessageDialog(frame, "Profile saved successfully!");
                frame.dispose();
                SwingUtilities.invokeLater(() -> new UserProfile(username, this.loggedInUserId));
            } else {
                JOptionPane.showMessageDialog(frame, "Failed to save profile.", "Error", JOptionPane.ERROR_MESSAGE);
            }
            finalStmt.close();
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(frame, "Database error: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        } finally {
            if (fis != null) {
                try {
                    fis.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }
    
    private void populateFormWithExistingData() {
        ProfileDetails details = userService.getProfileDetails(loggedInUserId);
        if (details != null) {
            descriptionArea.setText(details.getDescription());
            if (details.getBirthdate() != null) {
                UtilDateModel model = (UtilDateModel) datePicker.getModel();
                model.setValue(details.getBirthdate());
            }
            if (details.getProfilePic() != null) {
                profilePicLabel.setText("Current image is set.");
            }
        }
    }
}

class DateLabelFormatter extends AbstractFormatter {
    private final String datePattern = "yyyy-MM-dd";
    private final SimpleDateFormat dateFormatter = new SimpleDateFormat(datePattern);

    @Override
    public Object stringToValue(String text) throws ParseException {
        return dateFormatter.parseObject(text);
    }

    @Override
    public String valueToString(Object value) throws ParseException {
        if (value != null) {
            Calendar cal = (Calendar) value;
            return dateFormatter.format(cal.getTime());
        }
        return "";
    }
}