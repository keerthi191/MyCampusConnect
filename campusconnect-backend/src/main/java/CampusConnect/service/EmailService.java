
package CampusConnect.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${campusconnect.admin.email}")
    private String adminEmail;

    @Value("${campusconnect.mail.from}")
    private String senderEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    // Send OTP for student email verification and password reset
    public void sendOtp(String toEmail, String otp) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(toEmail);
        message.setSubject("CampusConnect - OTP Verification");

        message.setText(
                "Welcome to CampusConnect!\n\n"
                + "Your OTP is: " + otp + "\n\n"
                + "This OTP is valid for 5 minutes.\n\n"
                + "Please do not share this code with anyone.\n\n"
                + "Regards,\nCampusConnect Team"
        );

        mailSender.send(message);
    }

    // Notify admin when a student requests issue resolution
    public void sendResolutionRequestNotification(
            Long reportId,
            String reportTitle,
            String studentName,
            String category) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(adminEmail);

        message.setSubject(
                "CampusConnect - Issue Resolution Request #" + reportId
        );

        message.setText(
                "Hello Admin,\n\n"
                + "A student has requested resolution verification for an issue.\n\n"
                + "Issue ID: " + reportId + "\n"
                + "Issue Title: " + reportTitle + "\n"
                + "Category: " + category + "\n"
                + "Reported By: " + studentName + "\n\n"
                + "Please log in to CampusConnect and review the issue.\n\n"
                + "Regards,\n"
                + "CampusConnect Team"
        );

        mailSender.send(message);
    }
}
