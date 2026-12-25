package bg.elsys.clinic.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

/**
 * Settings read from application.properties and environment variables.
 *
 * @param cryptoKey           the secret that protects patients' ЕГН; required, set CLINIC_CRYPTO_KEY
 * @param adminPassword       the first administrator's password; when empty, a random one is generated and logged once
 * @param verificationBaseUrl the address printed as a QR code on documents
 * @param uploadDir           the folder where attached files are kept
 */
@ConfigurationProperties(prefix = "clinic")
public record ClinicProperties(String cryptoKey, String adminPassword, String verificationBaseUrl, Path uploadDir) {

    public ClinicProperties {
        if (cryptoKey == null || cryptoKey.isBlank()) {
            throw new IllegalStateException(
                    "Задайте тайна CLINIC_CRYPTO_KEY в средата (променлива на средата). Тя защитава ЕГН-тата.");
        }
        if (verificationBaseUrl == null || verificationBaseUrl.isBlank()) {
            verificationBaseUrl = "http://localhost:8080/verify";
        }
        if (uploadDir == null) {
            uploadDir = Path.of("uploads");
        }
    }
}
