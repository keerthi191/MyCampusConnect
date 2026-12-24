
package CampusConnect.controller;

import java.util.Map;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import CampusConnect.otp.OtpService;
import CampusConnect.service.EmailService;
import CampusConnect.student.Student;
import CampusConnect.student.StudentRepository;
@CrossOrigin(
    origins = {
        "http://127.0.0.1:5500",
        "https://mycampusconnect-eba0.netlify.app"
    }
)
@RestController
@RequestMapping("/api/auth")
public class PasswordResetController {

    private final OtpService otpService;
    private final EmailService emailService;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;

    public PasswordResetController(
            OtpService otpService,
            EmailService emailService,
            StudentRepository studentRepository,
            PasswordEncoder passwordEncoder) {

        this.otpService = otpService;
        this.emailService = emailService;
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // STEP 1: Send password reset OTP
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");

        if (email == null || email.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Email is required.")
            );
        }

        email = email.trim().toLowerCase();

        Optional<Student> studentOptional =
                studentRepository.findByEmail(email);

        if (studentOptional.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                    "message",
                    "If the account exists, a password reset OTP has been sent."
            ));
        }

        String otp = otpService.generateOtp(email);

        emailService.sendOtp(email, otp);

        return ResponseEntity.ok(Map.of(
                "message",
                "If the account exists, a password reset OTP has been sent."
        ));
    }

    // STEP 2: Verify password reset OTP
    @PostMapping("/verify-reset-otp")
    public ResponseEntity<?> verifyResetOtp(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");
        String otp = request.get("otp");

        if (email == null || otp == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Email and OTP are required.")
            );
        }

        email = email.trim().toLowerCase();

        Optional<Student> student =
                studentRepository.findByEmail(email);

        if (student.isEmpty()) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Invalid or expired OTP.")
            );
        }

        boolean valid = otpService.verifyOtp(email, otp.trim());

        if (!valid) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Invalid or expired OTP.")
            );
        }

        otpService.markResetVerified(email);

        return ResponseEntity.ok(Map.of(
                "message", "OTP verified successfully. You can reset your password."
        ));
    }

    // STEP 3: Reset password only after OTP verification
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");
        String newPassword = request.get("newPassword");

        if (email == null || newPassword == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Email and new password are required.")
            );
        }

        email = email.trim().toLowerCase();

        if (newPassword.length() < 8) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Password must contain at least 8 characters.")
            );
        }

        if (!otpService.isResetVerified(email)) {
            return ResponseEntity.status(403).body(
                    Map.of("message", "Please verify your OTP before resetting your password.")
            );
        }

        Optional<Student> studentOptional =
                studentRepository.findByEmail(email);

        if (studentOptional.isEmpty()) {
            otpService.clearResetVerified(email);

            return ResponseEntity.badRequest().body(
                    Map.of("message", "Unable to reset password.")
            );
        }

        Student student = studentOptional.get();

        student.setPassword(passwordEncoder.encode(newPassword));

        studentRepository.save(student);

        otpService.clearResetVerified(email);

        return ResponseEntity.ok(Map.of(
                "message", "Password reset successful. Please log in with your new password."
        ));
    }
}
