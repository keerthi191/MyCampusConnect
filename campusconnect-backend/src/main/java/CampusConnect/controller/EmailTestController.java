
package CampusConnect.controller;

import CampusConnect.service.EmailService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/email")
public class EmailTestController {

    private final EmailService emailService;

    public EmailTestController(EmailService emailService) {
        this.emailService = emailService;
    }

    @GetMapping("/test")
    public String testEmail(@RequestParam String to) {

        emailService.sendOtp(to, "123456");

        return "Test email sent successfully!";
    }
}
