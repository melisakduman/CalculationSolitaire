package calcsol.storage;

/**
 * A checked exception for file problems (missing, unreadable, malformed,
 * unsupported or not writable). The message is written for the user.
 */
public class StorageException extends Exception {

    private static final long serialVersionUID = 1L;

    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
