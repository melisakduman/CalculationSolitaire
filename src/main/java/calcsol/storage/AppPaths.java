package calcsol.storage;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Where the application keeps its files.
 * Default: a folder ".calculation-solitaire" in the user's home folder.
 * It can be changed with the system property calcsol.dataDir, for example:
 *   java -Dcalcsol.dataDir=./my-data -jar CalculationSolitaire.jar
 */
public final class AppPaths {

    private AppPaths() {
        // utility class
    }

    public static Path dataDirectory() {
        String custom = System.getProperty("calcsol.dataDir");
        if (custom != null && !custom.trim().isEmpty()) {
            return Paths.get(custom.trim());
        }
        return Paths.get(System.getProperty("user.home"), ".calculation-solitaire");
    }

    public static Path historyFile() {
        return dataDirectory().resolve("history.csv");
    }

    public static Path settingsFile() {
        return dataDirectory().resolve("settings.properties");
    }

    public static Path savesDirectory() {
        return dataDirectory().resolve("saves");
    }
}
