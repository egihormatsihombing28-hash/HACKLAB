package hacklab.core;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.*;
import java.util.Base64;

/** Password hashing: PBKDF2-HMAC-SHA256 + salt acak (bawaan JDK, tanpa library tambahan). */
public final class PasswordUtil {
    private static final int ITER = 120_000;
    private PasswordUtil() {}

    public static byte[] pbkdf2(char[] pw, byte[] salt, int iter) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(pw, salt, iter, 256)).getEncoded();
        } catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
    }

    public static String hash(String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        Base64.Encoder b = Base64.getEncoder();
        return "pbkdf2$" + ITER + "$" + b.encodeToString(salt) + "$" + b.encodeToString(pbkdf2(password.toCharArray(), salt, ITER));
    }

    public static boolean verify(String password, String stored) {
        try {
            String[] p = stored.split("\\$");
            if (p.length != 4 || !p[0].equals("pbkdf2")) return false;
            byte[] salt = Base64.getDecoder().decode(p[2]);
            byte[] expected = Base64.getDecoder().decode(p[3]);
            return MessageDigest.isEqual(expected, pbkdf2(password.toCharArray(), salt, Integer.parseInt(p[1])));
        } catch (RuntimeException e) { return false; }
    }
}
