package bg.elsys.clinic.infrastructure.files;

import bg.elsys.clinic.config.ClinicProperties;
import bg.elsys.clinic.service.FileStorage;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Keeps files in a folder on the disk. Files get random names, so a user's file name can never
 * point outside the folder.
 */
@Component
public class LocalFileStorage implements FileStorage {

    private final Path root;

    public LocalFileStorage(ClinicProperties properties) {
        this.root = properties.uploadDir().toAbsolutePath().normalize();
    }

    @Override
    public String store(InputStream content) throws IOException {
        Files.createDirectories(root);
        String storedName = UUID.randomUUID().toString();
        Files.copy(content, resolve(storedName));
        return storedName;
    }

    @Override
    public Path resolve(String storedName) {
        if (storedName == null || !storedName.matches("[0-9a-f-]{36}")) {
            throw new IllegalArgumentException("Невалидно име на файл");
        }
        return root.resolve(storedName).normalize();
    }

    @Override
    public void delete(String storedName) throws IOException {
        Files.deleteIfExists(resolve(storedName));
    }
}
