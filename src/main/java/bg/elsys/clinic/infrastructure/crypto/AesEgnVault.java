package bg.elsys.clinic.infrastructure.crypto;

import bg.elsys.clinic.config.ClinicProperties;
import bg.elsys.clinic.domain.Egn;
import bg.elsys.clinic.service.PersonalNumberVault;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * AES-256-GCM encryption for the ЕГН, and HMAC-SHA256 for searching it.
 *
 * <p>Two keys are derived from the one secret in {@code CLINIC_CRYPTO_KEY}: one for encryption and one
 * for the search hash. A fresh random IV is used for every encryption, so the same ЕГН gives a different
 * ciphertext each time.
 */
@Component
public class AesEgnVault implements PersonalNumberVault {

    private static final String CIPHER = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKey encryptionKey;
    private final SecretKey searchKey;
    private final SecureRandom random = new SecureRandom();

    public AesEgnVault(ClinicProperties properties) {
        byte[] secret = properties.cryptoKey().getBytes(StandardCharsets.UTF_8);
        this.encryptionKey = new SecretKeySpec(derive("enc", secret), "AES");
        this.searchKey = new SecretKeySpec(derive("hmac", secret), "HmacSHA256");
    }

    @Override
    public String encrypt(Egn egn) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, new GCMParameterSpec(TAG_BITS, iv));
            byte[] cipherText = cipher.doFinal(egn.value().getBytes(StandardCharsets.UTF_8));
            ByteBuffer packed = ByteBuffer.allocate(iv.length + cipherText.length).put(iv).put(cipherText);
            return Base64.getEncoder().encodeToString(packed.array());
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("ЕГН не можа да бъде шифровано", failure);
        }
    }

    @Override
    public Egn decrypt(String encrypted) {
        try {
            ByteBuffer packed = ByteBuffer.wrap(Base64.getDecoder().decode(encrypted));
            byte[] iv = new byte[IV_BYTES];
            packed.get(iv);
            byte[] cipherText = new byte[packed.remaining()];
            packed.get(cipherText);
            Cipher cipher = Cipher.getInstance(CIPHER);
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey, new GCMParameterSpec(TAG_BITS, iv));
            return Egn.parse(new String(cipher.doFinal(cipherText), StandardCharsets.UTF_8));
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("ЕГН не можа да бъде разшифровано: проверете CLINIC_CRYPTO_KEY", failure);
        }
    }

    @Override
    public String searchKey(Egn egn) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(searchKey);
            return HexFormat.of().formatHex(mac.doFinal(egn.value().getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("Търсенето по ЕГН не може да се подготви", failure);
        }
    }

    private static byte[] derive(String purpose, byte[] secret) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(purpose.getBytes(StandardCharsets.UTF_8));
            digest.update((byte) ':');
            return digest.digest(secret);
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException(failure);
        }
    }
}
