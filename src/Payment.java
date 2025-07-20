import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.sql.*;

import javax.imageio.ImageIO;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

public class Payment {

    public static void generateQRCode(String data, String filePath, int width, int height) throws WriterException, IOException {
        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        BitMatrix bitMatrix = qrCodeWriter.encode(data, BarcodeFormat.QR_CODE, width, height);

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                image.setRGB(x, y, bitMatrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF); // black or white
            }
        }

        ImageIO.write(image, "png", new File(filePath));
        System.out.println("QR Code generated at: " + filePath);
    }

    public void simulatePayment(String userId) {
        System.out.println("Waiting for QR to be scanned...");
        try {
            Thread.sleep(15000); // wait 15 seconds
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        System.out.println("QR scanned! Payment Successful for user: " + userId);

        // Log attempt
        PaymentDatabaseLogger.logAttempt(userId, "SUCCESS");

        // Update user status
        updateUserToPremium(userId);
    }

    private void updateUserToPremium(String userId) {
        String url = "jdbc:mysql://localhost:3306/payment";
        String dbUser = "root";
        String dbPassword = "";

        try {
            Connection conn = DriverManager.getConnection(url, dbUser, dbPassword);
            String query = "UPDATE users SET status = 'premium' WHERE username = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, userId);

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                System.out.println("User upgraded to Premium in database.");
            } else {
                System.out.println("User not found in database.");
            }

            stmt.close();
            conn.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        Payment payment = new Payment();
        try {
            String paymentLink = "upi://pay?pa=TwitterClone@upi&pn=TwitterClone Premium&am=99.00";
            payment.generateQRCode(paymentLink, "payment_qr.png", 300, 300);

            payment.simulatePayment("user123");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static class PaymentDatabaseLogger {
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
    }
}