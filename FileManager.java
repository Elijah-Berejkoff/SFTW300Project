import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

/**
 * Saves, loads and clears the stored result file (File I/O layer).
 * This is the only class that reads from or writes to the file.
 */
public class FileManager {
    public static final String DEFAULT_FILE_NAME = "simulation_results.txt";

    String filePath;
    String fileName;
    boolean fileExists;
    boolean lastOperationSucessful;
    String lastErrorMessage;

    public FileManager() {
        this(DEFAULT_FILE_NAME);
    }

    public FileManager(String filePath) {
        setFilePath(filePath);
    }

    void setFilePath(String filePath) {
        this.filePath = filePath;
        this.fileName = filePath == null ? null : Paths.get(filePath).getFileName().toString();
        this.fileExists = filePath != null && Files.exists(Paths.get(filePath));
    }

    /** Overwrites the file with the given data. */
    boolean saveResults(String data) {
        return write(data, false);
    }

    /** Adds the data to the end of the file, so several runs can be compared later. */
    boolean appendResults(String data) {
        return write(data, true);
    }

    private boolean write(String data, boolean append) {
        if (!hasPath()) {
            return fail("No result file has been chosen.");
        }
        try {
            Path path = Paths.get(filePath);
            if (append) {
                Files.write(path, data.getBytes(StandardCharsets.UTF_8),
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } else {
                Files.write(path, data.getBytes(StandardCharsets.UTF_8));
            }
            fileExists = Files.exists(path);
            return succeed();
        } catch (IOException | RuntimeException e) {
            return fail("Could not write to " + getAbsolutePath() + ": " + e.getMessage());
        }
    }

    /** Returns the file contents, or "" if it cannot be read (check getOperationalStatus). */
    String loadResults() {
        if (!hasPath()) {
            fail("No result file has been chosen.");
            return "";
        }
        try {
            Path path = Paths.get(filePath);
            if (!Files.exists(path) || Files.isDirectory(path)) {
                fileExists = false;
                fail("The result file " + getAbsolutePath() + " does not exist. Save some results first.");
                return "";
            }
            String data = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            fileExists = true;
            succeed();
            return data;
        } catch (IOException | RuntimeException e) {
            fail("Could not read " + getAbsolutePath() + ": " + e.getMessage());
            return "";
        }
    }

    /** Empties the file. A file that does not exist already counts as blank. */
    boolean clearResults() {
        if (!hasPath()) {
            return fail("No result file has been chosen.");
        }
        try {
            Path path = Paths.get(filePath);
            if (!Files.exists(path)) {
                fileExists = false;
                return succeed();
            }
            Files.write(path, new byte[0]);
            fileExists = true;
            return succeed();
        } catch (IOException | RuntimeException e) {
            return fail("Could not clear " + getAbsolutePath() + ": " + e.getMessage());
        }
    }

    boolean checkFileExists() {
        if (!hasPath()) {
            fileExists = false;
            return false;
        }
        try {
            fileExists = Files.exists(Paths.get(filePath));
        } catch (RuntimeException e) {
            fileExists = false;
        }
        return fileExists;
    }

    boolean createFile() {
        if (!hasPath()) {
            return fail("No result file has been chosen.");
        }
        try {
            Path path = Paths.get(filePath);
            if (!Files.exists(path)) {
                Files.createFile(path);
            }
            fileExists = Files.exists(path);
            return fileExists ? succeed() : fail("Could not create " + getAbsolutePath());
        } catch (IOException | RuntimeException e) {
            fileExists = false;
            return fail("Could not create " + getAbsolutePath() + ": " + e.getMessage());
        }
    }

    boolean validateFile() {
        if (!hasPath()) {
            return fail("No result file has been chosen.");
        }
        try {
            Path path = Paths.get(filePath);
            boolean valid = Files.exists(path) && Files.isReadable(path) && Files.isWritable(path);
            fileExists = Files.exists(path);
            return valid ? succeed() : fail(getAbsolutePath() + " is missing or cannot be read and written.");
        } catch (RuntimeException e) {
            fileExists = false;
            return fail(e.getMessage());
        }
    }

    private boolean hasPath() {
        return filePath != null && !filePath.isEmpty();
    }

    private boolean succeed() {
        lastOperationSucessful = true;
        lastErrorMessage = null;
        return true;
    }

    private boolean fail(String message) {
        lastOperationSucessful = false;
        lastErrorMessage = message;
        return false;
    }

    String getFilePath() {
        return filePath;
    }

    String getAbsolutePath() {
        return hasPath() ? Paths.get(filePath).toAbsolutePath().toString() : "";
    }

    String getLastErrorMessage() {
        return lastErrorMessage;
    }

    boolean getOperationalStatus() {
        return lastOperationSucessful;
    }
}
