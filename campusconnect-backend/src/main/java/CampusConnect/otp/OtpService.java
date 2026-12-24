
package CampusConnect.otp;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

@Service
public class OtpService {

    private final SecureRandom secureRandom = new SecureRandom();

    private final ConcurrentHashMap<String, OtpData> otpStorage =
            new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, LocalDateTime> verifiedResetEmails =
            new ConcurrentHashMap<>();

    // Generate a 6-digit OTP valid for 5 minutes.
    public String generateOtp(String email) {
        String otp = String.format(
                "%06d",
                secureRandom.nextInt(1_000_000)
        );

        LocalDateTime expiryTime = LocalDateTime.now().plusMinutes(5);

        otpStorage.put(email, new OtpData(otp, expiryTime));

        return otp;
    }

    // Verify OTP and check expiry.
    public boolean verifyOtp(String email, String enteredOtp) {
        OtpData storedData = otpStorage.get(email);

        if (storedData == null) {
            return false;
        }

        if (LocalDateTime.now().isAfter(storedData.expiryTime)) {
            otpStorage.remove(email);
            return false;
        }

        if (!storedData.otp.equals(enteredOtp)) {
            return false;
        }

        otpStorage.remove(email);

        return true;
    }

    // Mark email as verified for password reset.
    public void markResetVerified(String email) {
        verifiedResetEmails.put(
                email,
                LocalDateTime.now().plusMinutes(5)
        );
    }

    // Check whether password-reset verification is still valid.
    public boolean isResetVerified(String email) {
        LocalDateTime expiry = verifiedResetEmails.get(email);

        if (expiry == null) {
            return false;
        }

        if (LocalDateTime.now().isAfter(expiry)) {
            verifiedResetEmails.remove(email);
            return false;
        }

        return true;
    }

    // Clear password-reset verification.
    public void clearResetVerified(String email) {
        verifiedResetEmails.remove(email);
    }

    // Remove OTP.
    public void removeOtp(String email) {
        otpStorage.remove(email);
    }

    private static class OtpData {
        private final String otp;
        private final LocalDateTime expiryTime;

        private OtpData(String otp, LocalDateTime expiryTime) {
            this.otp = otp;
            this.expiryTime = expiryTime;
        }
    }
}
