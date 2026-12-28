package bg.elsys.clinic.infrastructure.files;

import bg.elsys.clinic.config.ClinicProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileStorageTest {

    @TempDir
    Path folder;

    @Test
    void storedFileIsFoundByItsNewName() throws IOException {
        LocalFileStorage storage = storage();
        byte[] content = {1, 2, 3};

        String name = storage.store(new ByteArrayInputStream(content));

        assertThat(storage.resolve(name)).hasBinaryContent(content).startsWith(folder.resolve("files").toAbsolutePath());
    }

    @Test
    void nameThatPointsOutsideTheFolderIsRefused() {
        for (String name : new String[]{"../secret", "/etc/passwd", "", null}) {
            assertThatThrownBy(() -> storage().resolve(name)).as(String.valueOf(name))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    /** The folder does not exist yet, as on the first start. */
    private LocalFileStorage storage() {
        return new LocalFileStorage(new ClinicProperties("key", null, null, folder.resolve("files")));
    }
}
