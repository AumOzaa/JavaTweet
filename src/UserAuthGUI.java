import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.security.MessageDigest;
import java.sql.*;
import java.nio.charset.StandardCharsets;
import com.formdev.flatlaf.themes.FlatMacDarkLaf; // New import

public class UserAuthGUI {

    private JFrame frame;
    private Connection connection;

    public UserAuthGUI() {
        connectDB();
        showInitialWindow();
    }

    private void connectDB() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection("jdbc:mysql://localhost:3306/User", "root", "");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Database connection failed: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showInitialWindow() {
        frame = new JFrame("Twitter Clone");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.setLayout(new GridBagLayout());
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        // Title Label
        JLabel titleLabel = new JLabel("Twitter Clone");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 48));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        frame.add(titleLabel, gbc);

        // Buttons
        JButton loginBtn = new JButton("Login");
        loginBtn.setPreferredSize(new Dimension(120, 50));
        
        JButton signupBtn = new JButton("Sign Up");
        signupBtn.setPreferredSize(new Dimension(120, 50));

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        frame.add(loginBtn, gbc);
        
        gbc.gridx = 1;
        gbc.gridy = 1;
        frame.add(signupBtn, gbc);
        
        loginBtn.addActionListener(e -> { frame.dispose(); showLoginWindow(); });
        signupBtn.addActionListener(e -> { frame.dispose(); showSignupWindow(); });

        frame.setVisible(true);
    }

    // --- REWRITTEN FOR BETTER LAYOUT ---
    private void showSignupWindow() {
        JFrame signupFrame = new JFrame("Sign Up - Twitter Clone");
        signupFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        signupFrame.setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel panel = new JPanel(new GridBagLayout());
        signupFrame.add(panel);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        // Title Label
        JLabel titleLabel = new JLabel("Create Your Account");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 48));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        panel.add(titleLabel, gbc);

        // Form Fields
        JTextField nameField = new JTextField(20);
        JTextField emailField = new JTextField(20);
        JTextField usernameField = new JTextField(20);
        JPasswordField passwordField = new JPasswordField(20);

        // Name
        gbc.gridy = 1; gbc.gridwidth = 1; gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("Name:"), gbc);
        gbc.gridx = 1; gbc.anchor = GridBagConstraints.WEST;
        panel.add(nameField, gbc);

        // Email
        gbc.gridx = 0; gbc.gridy = 2; gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1; gbc.anchor = GridBagConstraints.WEST;
        panel.add(emailField, gbc);
        
        // Username
        gbc.gridx = 0; gbc.gridy = 3; gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1; gbc.anchor = GridBagConstraints.WEST;
        panel.add(usernameField, gbc);

        // Password
        gbc.gridx = 0; gbc.gridy = 4; gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1; gbc.anchor = GridBagConstraints.WEST;
        panel.add(passwordField, gbc);
        
        // Submit Button
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.CENTER;
        JButton submitBtn = new JButton("Sign Up");
        submitBtn.setPreferredSize(new Dimension(120, 40));
        panel.add(submitBtn, gbc);

        submitBtn.addActionListener(e -> {
            String name = nameField.getText();
            String email = emailField.getText();
            String username = usernameField.getText();
            String password = new String(passwordField.getPassword());
            
            if (name.isEmpty() || email.isEmpty() || username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(signupFrame, "All fields are required.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            String hashedPassword = hashPassword(password);
            try {
                // --- MODIFIED TO GET THE NEW USER'S ID ---
                String sql = "INSERT INTO userAuth (name, email, username, password) VALUES (?, ?, ?, ?)";
                PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                
                stmt.setString(1, name);
                stmt.setString(2, email);
                stmt.setString(3, username);
                stmt.setString(4, hashedPassword);
                int affectedRows = stmt.executeUpdate();

                // --- NEW: SMOOTHER SIGNUP FLOW ---
                if (affectedRows > 0) {
                    // Get the ID of the new user we just created
                    try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            int newUserId = generatedKeys.getInt(1);
                            JOptionPane.showMessageDialog(signupFrame, "Signup successful! Please set up your profile.");
                            signupFrame.dispose();
                            // Go directly to profile setup
                            new User(username, newUserId);
                        }
                    }
                } else {
                     JOptionPane.showMessageDialog(signupFrame, "Signup failed, please try again.");
                }

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(signupFrame, "Signup failed: " + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        signupFrame.setVisible(true);
    }

    private void showLoginWindow() {
        JFrame loginFrame = new JFrame("Login - Twitter Clone");
        loginFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        loginFrame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        
        JPanel panel = new JPanel(new GridBagLayout());
        loginFrame.add(panel);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        // Title Label
        JLabel titleLabel = new JLabel("Login to Your Account");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 48));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.CENTER;
        panel.add(titleLabel, gbc);

        // Email
        gbc.gridy = 1; gbc.gridwidth = 1; gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1; gbc.anchor = GridBagConstraints.WEST;
        JTextField emailField = new JTextField(20);
        panel.add(emailField, gbc);

        // Password
        gbc.gridx = 0; gbc.gridy = 2; gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1; gbc.anchor = GridBagConstraints.WEST;
        JPasswordField passwordField = new JPasswordField(20);
        panel.add(passwordField, gbc);

        // Login Button
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.CENTER;
        JButton loginBtn = new JButton("Login");
        loginBtn.setPreferredSize(new Dimension(100, 40));
        panel.add(loginBtn, gbc);

        loginBtn.addActionListener(e -> {
            String email = emailField.getText();
            String password = new String(passwordField.getPassword());
            
            if (email.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(loginFrame, "Email and password cannot be empty.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            String hashedPassword = hashPassword(password);
            try {
                PreparedStatement stmt = connection.prepareStatement(
                        "SELECT * FROM userAuth WHERE email = ? AND password = ?");
                stmt.setString(1, email);
                stmt.setString(2, hashedPassword);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    String username = rs.getString("username");
                    int loggedInUserId = rs.getInt("id"); 
                    JOptionPane.showMessageDialog(loginFrame, "Login successful! Welcome " + rs.getString("name"));
                    loginFrame.dispose();
                    if (hasUserProfile(username)) {
                        // If profile exists, go directly to the feed
                        new Posts(loggedInUserId);
                    } else {
                        // If no profile, go to the setup page
                        new User(username, loggedInUserId);
                    }
                } else {
                    JOptionPane.showMessageDialog(loginFrame, "Invalid email or password!", "Login Failed", JOptionPane.ERROR_MESSAGE);
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(loginFrame, "Login failed: " + ex.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        loginFrame.setVisible(true);
    }

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // --- NEW HELPER METHOD TO CHECK FOR A PROFILE ---
    private boolean hasUserProfile(String username) {
        try {
            String sql = "SELECT COUNT(*) FROM user WHERE username = ?";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(new FlatMacDarkLaf());
        } catch (UnsupportedLookAndFeelException e) {
            System.err.println("Failed to set LaF: " + e.getMessage());
        }

        SwingUtilities.invokeLater(() -> {
            new UserAuthGUI();
        }); 
    }
}