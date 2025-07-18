import javax.swing.*;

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

                        // Call your existing Payment.generateQR
                        Payment.generateQRCode(data ,path.toString(), 200 ,200);

                        // Set QR to GUI
                        ImageIcon icon = new ImageIcon(filename);
                        Image scaled = icon.getImage().getScaledInstance(200, 200, Image.SCALE_SMOOTH);
                        qrLabel.setIcon(new ImageIcon(scaled));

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
