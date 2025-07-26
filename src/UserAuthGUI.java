import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.security.MessageDigest;
import java.sql.*;
import java.nio.charset.StandardCharsets;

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
            JOptionPane.showMessageDialog(null, "Database connection failed: " + e.getMessage());
        }
    }

    private void showInitialWindow() {
        frame = new JFrame("User Login/Signup");
        frame.setSize(400, 200);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new FlowLayout());

        JButton loginBtn = new JButton("Login");
        JButton signupBtn = new JButton("Sign Up");

        loginBtn.addActionListener(e -> {
            frame.dispose();
            showLoginWindow();
        });

        signupBtn.addActionListener(e -> {
            frame.dispose();
            showSignupWindow();
        });

        frame.add(loginBtn);
        frame.add(signupBtn);
        frame.setVisible(true);
    }

    private void showSignupWindow() {
        JFrame signupFrame = new JFrame("Sign Up");
        signupFrame.setSize(400, 300);
        signupFrame.setLayout(new GridLayout(6, 2));

        JTextField nameField = new JTextField();
        JTextField emailField = new JTextField();
        JTextField usernameField = new JTextField();
        JPasswordField passwordField = new JPasswordField();

        signupFrame.add(new JLabel("Name:"));
        signupFrame.add(nameField);
        signupFrame.add(new JLabel("Email:"));
        signupFrame.add(emailField);
        signupFrame.add(new JLabel("Username:"));
        signupFrame.add(usernameField);
        signupFrame.add(new JLabel("Password:"));
        signupFrame.add(passwordField);

        JButton submitBtn = new JButton("Sign Up");
        signupFrame.add(submitBtn);

        submitBtn.addActionListener(e -> {
            String name = nameField.getText();
            String email = emailField.getText();
            String username = usernameField.getText();
            String password = new String(passwordField.getPassword());
            String hashedPassword = hashPassword(password);

            try {
                PreparedStatement stmt = connection.prepareStatement(
                        "INSERT INTO userAuth (name, email, username, password) VALUES (?, ?, ?, ?)");
                stmt.setString(1, name);
                stmt.setString(2, email);
                stmt.setString(3, username);
                stmt.setString(4, hashedPassword);
                stmt.executeUpdate();

                JOptionPane.showMessageDialog(signupFrame, "Signup successful!");
                signupFrame.dispose();
                showLoginWindow();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(signupFrame, "Signup failed: " + ex.getMessage());
            }
        });

        signupFrame.setVisible(true);
    }

    private void showLoginWindow() {
        JFrame loginFrame = new JFrame("Login");
        loginFrame.setSize(350, 200);
        loginFrame.setLayout(new GridLayout(4, 2));

        JTextField emailField = new JTextField();
        JPasswordField passwordField = new JPasswordField();

        loginFrame.add(new JLabel("Email:"));
        loginFrame.add(emailField);
        loginFrame.add(new JLabel("Password:"));
        loginFrame.add(passwordField);

        JButton loginBtn = new JButton("Login");
        loginFrame.add(loginBtn);

        loginBtn.addActionListener(e -> {
            String email = emailField.getText();
            String password = new String(passwordField.getPassword());
            String hashedPassword = hashPassword(password);

            try {
                PreparedStatement stmt = connection.prepareStatement(
                        "SELECT * FROM userAuth WHERE email = ? AND password = ?");
                stmt.setString(1, email);
                stmt.setString(2, hashedPassword);
                ResultSet rs = stmt.executeQuery();

                if (rs.next()) {
                    String username = rs.getString("username");
                    JOptionPane.showMessageDialog(loginFrame, "Login successful! Welcome " + rs.getString("name"));
                    loginFrame.dispose();

                    // 🧠 🔗 GOAT LINK: Open Profile Setup Window
                    new User(username);

                } else {
                    JOptionPane.showMessageDialog(loginFrame, "Invalid credentials!");
                }

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(loginFrame, "Login failed: " + ex.getMessage());
            }
        });

        loginFrame.setVisible(true);
    }

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            return null;
        }
    }

    public static void main(String[] args) {
        new UserAuthGUI();
    }
}