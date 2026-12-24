
package CampusConnect.otp;

import java.security.SecureRandom;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

@Service
public class OtpService {

    private static class OtpData {
        private final String otp;
        private final long expiryTime;

        OtpData(String otp, long expiryTime) {
            this.otp = otp;
            this.expiryTime = expiryTime;
        }
    }

    private final Map<String, OtpData> otpStorage =
            new ConcurrentHashMap<>();

    private final Map<String, Long> verifiedResetEmails =
            new ConcurrentHashMap<>();

    private final SecureRandom random = new SecureRandom();

    private String normalize(String email) {
        return email.trim().toLowerCase();
    }

    // Generate 6-digit OTP valid for 5 minutes
    public String generateOtp(String email) {
        String key = normalize(email);

        String otp = String.format(
                "%06d", random.nextInt(1000000));

        long expiry = System.currentTimeMillis()
                + (5 * 60 * 1000);

        otpStorage.put(key, new OtpData(otp, expiry));

        verifiedResetEmails.remove(key);

        return otp;
    }

    // Verify OTP
    public boolean verifyOtp(String email, String enteredOtp) {
        if (email == null || enteredOtp == null) {
            return false;
        }

        String key = normalize(email);
        OtpData data = otpStorage.get(key);

        if (data == null) {
            return false;
        }

        if (System.currentTimeMillis() > data.expiryTime) {
            otpStorage.remove(key);
            return false;
        }

        if (!data.otp.equals(enteredOtp.trim())) {
            return false;
        }

        otpStorage.remove(key);
        return true;
    }

    // Mark password reset OTP as verified
    public void markResetVerified(String email) {
        verifiedResetEmails.put(
                normalize(email),
                System.currentTimeMillis() + (10 * 60 * 1000)
        );
    }

    // Check verified status
    public boolean isResetVerified(String email) {
        if (email == null) {
            return false;
        }

        String key = normalize(email);
        Long expiry = verifiedResetEmails.get(key);

        if (expiry == null) {
            return false;
        }

        if (System.currentTimeMillis() > expiry) {
            verifiedResetEmails.remove(key);
            return false;
        }

        return true;
    }

    // Clear verified status
    public void clearResetVerified(String email) {
        if (email != null) {
            verifiedResetEmails.remove(normalize(email));
        }
    }

    // Remove OTP
    public void removeOtp(String email) {
        if (email != null) {
            otpStorage.remove(normalize(email));
        }
    }
}
