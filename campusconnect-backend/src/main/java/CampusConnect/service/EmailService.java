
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

    public void sendOtp(String toEmail, String otp) {

        String subject = "CampusConnect - Password Reset OTP";

        String message =
                "Your CampusConnect OTP is: " + otp +
                "\n\nThis OTP is valid for 5 minutes." +
                "\n\nDo not share this OTP with anyone.";

        sendEmail(toEmail, subject, message);
    }

    public void sendResolutionRequestNotification(
            Long reportId,
            String reportTitle,
            String studentName,
            String category) {

        String subject =
                "CampusConnect - New Resolution Request";

        String message =
                "A new resolution request has been submitted.\n\n" +
                "Report ID: " + reportId + "\n" +
                "Report: " + reportTitle + "\n" +
                "Student: " + studentName + "\n" +
                "Category: " + category;

        sendEmail(adminEmail, subject, message);
    }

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
