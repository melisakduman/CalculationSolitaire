package calcsol.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Writes a text file safely: the text goes to a temporary file in the same
 * folder first, and only a complete temporary file replaces the real file.
 * If anything fails, the last valid file stays untouched.
 */
public final class AtomicFileWriter {

    private AtomicFileWriter() {
        // utility class
    }

    public static void write(Path target, String content) throws StorageException {
        Path absolute = target.toAbsolutePath();
        Path folder = absolute.getParent();
        Path temp = null;
        try {
            if (folder != null) {
                Files.createDirectories(folder);
            }
            temp = Files.createTempFile(folder, absolute.getFileName().toString(), ".tmp");
            Files.write(temp, content.getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                    // the original error below is the important one
                }
            }
            throw new StorageException("Could not write " + absolute.getFileName() + ": " + e.getMessage(), e);
        }
    }
}
