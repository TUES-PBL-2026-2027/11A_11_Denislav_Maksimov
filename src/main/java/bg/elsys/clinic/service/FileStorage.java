package bg.elsys.clinic.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/**
 * Keeps attached files. The service only ever sees a generated name, never the user's file name on disk.
 */
public interface FileStorage {

    /** Stores the content under a new generated name and returns that name. */
    String store(InputStream content) throws IOException;

    Path resolve(String storedName);

    void delete(String storedName) throws IOException;
}
