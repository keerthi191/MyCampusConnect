
package CampusConnect.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class EmailService {

    @Value("${campusconnect.admin.email}")
    private String adminEmail;

    @Value("${campusconnect.mail.from}")
    private String senderEmail;

    @Value("${BREVO_API_KEY}")
    private String brevoApiKey;

    private final RestClient restClient = RestClient.create();

    // Send OTP for registration and password reset
    public void sendOtp(String toEmail, String otp) {

        String subject = "CampusConnect - OTP Verification";

        String message =
                "Welcome to CampusConnect!\n\n"
                + "Your OTP is: " + otp + "\n\n"
                + "This OTP is valid for 5 minutes.\n\n"
                + "Please do not share this code with anyone.\n\n"
                + "Regards,\nCampusConnect Team";

        sendEmail(toEmail, subject, message);
    }

    // Notify admin when a student requests issue resolution
    public void sendResolutionRequestNotification(
            Long reportId,
            String reportTitle,
            String studentName,
            String category) {

        String subject =
                "CampusConnect - Issue Resolution Request #" + reportId;

        String message =
                "Hello Admin,\n\n"
                + "A student has requested resolution verification for an issue.\n\n"
                + "Issue ID: " + reportId + "\n"
                + "Issue Title: " + reportTitle + "\n"
                + "Category: " + category + "\n"
                + "Reported By: " + studentName + "\n\n"
                + "Please log in to CampusConnect and review the issue.\n\n"
                + "Regards,\n"
                + "CampusConnect Team";

        sendEmail(adminEmail, subject, message);
    }

    // Common Brevo HTTP API email sender
    private void sendEmail(
            String toEmail,
            String subject,
            String message) {

        Map<String, Object> requestBody = Map.of(
                "sender", Map.of(
                        "name", "CampusConnect",
                        "email", senderEmail
                ),
                "to", List.of(
                        Map.of("email", toEmail)
                ),
                "subject", subject,
                "textContent", message
        );

        restClient.post()
                .uri("https://api.brevo.com/v3/smtp/email")
                .header("api-key", brevoApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .toBodilessEntity();
    }
}
