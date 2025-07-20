import javax.swing.*;
import java.sql.*;
import com.google.zxing.WriterException;

import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

public class PaymentGUI extends JFrame {

    private JTextField amountField;
    private JLabel qrLabel;

    public PaymentGUI() {
        setTitle("Payment QR Generator");
        setSize(400, 500);
        setLayout(new FlowLayout());
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel instruction = new JLabel("Enter Amount:");
        amountField = new JTextField(20);
        JButton generateBtn = new JButton("Generate QR");
        qrLabel = new JLabel();  // To show QR

        add(instruction);
        add(amountField);
        add(generateBtn);
        add(qrLabel);

        generateBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                String amount = amountField.getText();
                if (!amount.isEmpty()) {
                    try {
                        String data = "upi://pay?pa=yourupi@bank&pn=TwitterClone&am=" + amount + "&cu=INR";
                        String filename = "payment_qr.png";
                        Path path = Paths.get(filename);
        
                        // Generate QR Code
                        Payment.generateQRCode(data ,path.toString(), 200 ,200);
                        ImageIcon icon = new ImageIcon(filename);
                        Image scaled = icon.getImage().getScaledInstance(200, 200, Image.SCALE_SMOOTH);
                        qrLabel.setIcon(new ImageIcon(scaled));
        
                        // Log as FAILED initially
                        PaymentDatabaseLogger.logAttempt("Yuvraj", "FAILED");
        
                        // Start 15-second timer to simulate scan
                        Timer timer = new Timer(15000, new ActionListener() {
                            public void actionPerformed(ActionEvent evt) {
                                PaymentDatabaseLogger.updateLatestAttemptStatus("Yuvraj", "SUCCESS");
                                JOptionPane.showMessageDialog(null, "Payment Successful!");
                            }
                        });
                        timer.setRepeats(false); // Only once
                        timer.start();
        
                    } catch (IOException | WriterException ex) {
                        JOptionPane.showMessageDialog(null, "Failed to generate QR: " + ex.getMessage());
                    }
                } else {
                    JOptionPane.showMessageDialog(null, "Please enter a valid amount.");
                }
            }
        });
        

        setVisible(true);
    }

    public static void main(String[] args) {
        new PaymentGUI();
    }
}

 class PaymentDatabaseLogger {

    public static void logAttempt(String username, String status) {
        String url = "jdbc:mysql://localhost:3306/payment";
        String dbUser = "root";
        String dbPassword = ""; 

        try {
            Connection conn = DriverManager.getConnection(url, dbUser, dbPassword);
            String query = "INSERT INTO payment_attempts (username, status) VALUES (?, ?)";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, username);
            stmt.setString(2, status);

            stmt.executeUpdate();
            System.out.println("Logged payment attempt to database.");

            stmt.close();
            conn.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public static void updateLatestAttemptStatus(String username, String newStatus) {
        String url = "jdbc:mysql://localhost:3306/payment";
        String dbUser = "root";
        String dbPassword = "";
    
        try {
            Connection conn = DriverManager.getConnection(url, dbUser, dbPassword);
            String query = "UPDATE payment_attempts SET status = ? WHERE username = ? ORDER BY id DESC LIMIT 1";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, newStatus);
            stmt.setString(2, username);
    
            stmt.executeUpdate();
            System.out.println("Updated latest attempt to SUCCESS.");
    
            stmt.close();
            conn.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
}