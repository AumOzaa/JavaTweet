import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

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
        // This is where you'd verify payment (for now, mock)
        System.out.println("Payment Successful for user: " + userId);
        
        // TODO: Update user status in DB to premium
    }

    public static void main(String[] args) {
        Payment payment = new Payment();
        try {
            String paymentLink = "upi://pay?pa=twiconnect@upi&pn=Twiconnect Premium&am=99.00";
            payment.generateQRCode(paymentLink, "payment_qr.png", 300, 300);
            payment.simulatePayment("user123");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}