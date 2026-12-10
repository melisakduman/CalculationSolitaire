package calcsol.storage;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

/**
 * Reads UTF-8 text files with clear error messages.
 */
public final class TextFiles {

    /** Files larger than this are rejected (a save file is only a few KB). */
    public static final long MAX_FILE_SIZE = 2L * 1024 * 1024;

    private TextFiles() {
        // utility class
    }

    /**
     * Reads the whole file as UTF-8. Invalid UTF-8 is reported instead of being
     * silently replaced.
     */
    public static String readUtf8(Path file) throws StorageException {
        try {
            if (Files.isDirectory(file)) {
                throw new StorageException(file.getFileName() + " is a folder, not a file.");
            }
            long size = Files.size(file);
            if (size > MAX_FILE_SIZE) {
                throw new StorageException(file.getFileName() + " is too large (" + size + " bytes).");
            }
            byte[] bytes = Files.readAllBytes(file);
            String text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
            if (text.startsWith("﻿")) {
                text = text.substring(1); // ignore a byte-order mark written by some editors
            }
            return text;
        } catch (NoSuchFileException e) {
            throw new StorageException("File not found: " + file.getFileName(), e);
        } catch (CharacterCodingException e) {
            throw new StorageException(file.getFileName() + " is not valid UTF-8 text.", e);
        } catch (IOException e) {
            throw new StorageException("Could not read " + file.getFileName() + ": " + e.getMessage(), e);
        }
    }
}
