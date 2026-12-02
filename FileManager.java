import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

public class FileManager {
    private static final String DEFAULT_FILE_NAME = "simulation_results.txt";

    private String filePath;
    private String fileName;
    private boolean fileExists;
    private boolean lastOperationSuccessful;

    // Default constructor saves results to simulation_results.txt in the working directory
    public FileManager() {
        this(DEFAULT_FILE_NAME);
    }

    public FileManager(String filePath) {
        this.fileExists = false;
        this.lastOperationSuccessful = false;
        this.setFilePath(filePath);
    }

    // Overwrites the file with the given data, creating the file and any missing folders
    public boolean saveResults(String data) {
        try {
            if (!this.hasFilePath()) {
                this.lastOperationSuccessful = false;
                return false;
            }

            Path path = Paths.get(this.filePath);
            this.createParentDirectories(path);

            if (data == null) {
                data = "";
            }
            Files.writeString(path, data);

            this.fileExists = Files.exists(path);
            this.lastOperationSuccessful = true;
            return true;

        } catch (IOException | InvalidPathException e) {
            this.lastOperationSuccessful = false;
            return false;
        }
    }

    // Adds data to the end of the file instead of replacing what is already there
    public boolean appendResults(String data) {
        try {
            if (!this.hasFilePath() || data == null) {
                this.lastOperationSuccessful = false;
                return false;
            }

            Path path = Paths.get(this.filePath);
            this.createParentDirectories(path);

            Files.writeString(path, data, StandardOpenOption.CREATE, StandardOpenOption.APPEND);

            this.fileExists = Files.exists(path);
            this.lastOperationSuccessful = true;
            return true;

        } catch (IOException | InvalidPathException e) {
            this.lastOperationSuccessful = false;
            return false;
        }
    }

    // Returns the file contents, or an empty string if the file could not be read
    public String loadResults() {
        try {
            if (!this.hasFilePath()) {
                this.lastOperationSuccessful = false;
                return "";
            }

            Path path = Paths.get(this.filePath);
            if (!Files.exists(path) || Files.isDirectory(path)) {
                this.fileExists = false;
                this.lastOperationSuccessful = false;
                return "";
            }

            String data = Files.readString(path);
            this.fileExists = true;
            this.lastOperationSuccessful = true;
            return data;

        } catch (IOException | InvalidPathException e) {
            this.lastOperationSuccessful = false;
            return "";
        }
    }

    // Empties the file but keeps it on disk
    public boolean clearResults() {
        try {
            if (!this.hasFilePath()) {
                this.lastOperationSuccessful = false;
                return false;
            }

            Path path = Paths.get(this.filePath);

            if (!Files.exists(path) || Files.isDirectory(path)) {
                this.fileExists = false;
                this.lastOperationSuccessful = false;
                return false;
            }

            Files.writeString(path, "");
            this.lastOperationSuccessful = true;
            return true;

        } catch (IOException | InvalidPathException e) {
            this.lastOperationSuccessful = false;
            return false;
        }
    }

    // Removes the file from disk
    public boolean deleteFile() {
        try {
            if (!this.hasFilePath()) {
                this.lastOperationSuccessful = false;
                return false;
            }

            Path path = Paths.get(this.filePath);
            boolean deleted = Files.deleteIfExists(path);

            this.fileExists = false;
            this.lastOperationSuccessful = deleted;
            return deleted;

        } catch (IOException | InvalidPathException e) {
            this.lastOperationSuccessful = false;
            return false;
        }
    }

    public boolean checkFileExists() {
        try {
            if (!this.hasFilePath()) {
                this.fileExists = false;
                this.lastOperationSuccessful = false;
                return false;
            }

            Path path = Paths.get(this.filePath);
            this.fileExists = Files.exists(path);
            this.lastOperationSuccessful = this.fileExists;
            return this.fileExists;

        } catch (InvalidPathException e) {
            this.fileExists = false;
            this.lastOperationSuccessful = false;
            return false;
        }
    }

    // Creates an empty file if one does not already exist
    public boolean createFile() {
        try {
            if (!this.hasFilePath()) {
                this.lastOperationSuccessful = false;
                return false;
            }

            Path path = Paths.get(this.filePath);
            this.createParentDirectories(path);

            if (!Files.exists(path)) {
                Files.createFile(path);
            }

            this.fileExists = Files.exists(path);
            this.lastOperationSuccessful = this.fileExists;
            return this.fileExists;

        } catch (IOException | InvalidPathException e) {
            this.fileExists = false;
            this.lastOperationSuccessful = false;
            return false;
        }
    }

    // A file is valid if it exists, is not a folder, and can be read and written
    public boolean validateFile() {
        try {
            if (!this.hasFilePath()) {
                this.lastOperationSuccessful = false;
                return false;
            }

            Path path = Paths.get(this.filePath);

            this.fileExists = Files.exists(path);
            boolean valid = this.fileExists
                    && !Files.isDirectory(path)
                    && Files.isReadable(path)
                    && Files.isWritable(path);
            this.lastOperationSuccessful = valid;
            return valid;

        } catch (InvalidPathException e) {
            this.fileExists = false;
            this.lastOperationSuccessful = false;
            return false;
        }
    }

    // Sets the path and keeps fileName in step with it
    public boolean setFilePath(String filePath) {
        if (filePath == null || filePath.trim().isEmpty()) {
            this.lastOperationSuccessful = false;
            return false;
        }

        try {
            Path path = Paths.get(filePath.trim());
            this.filePath = path.toString();
            this.fileName = path.getFileName().toString();
            this.fileExists = Files.exists(path);
            this.lastOperationSuccessful = true;
            return true;

        } catch (InvalidPathException e) {
            this.lastOperationSuccessful = false;
            return false;
        }
    }

    // Changes only the file name and keeps the current folder
    public boolean setFileName(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            this.lastOperationSuccessful = false;
            return false;
        }

        try {
            Path parent = this.hasFilePath() ? Paths.get(this.filePath).getParent() : null;
            Path newPath = (parent == null) ? Paths.get(fileName.trim()) : parent.resolve(fileName.trim());
            return this.setFilePath(newPath.toString());

        } catch (InvalidPathException e) {
            this.lastOperationSuccessful = false;
            return false;
        }
    }

    private boolean hasFilePath() {
        return this.filePath != null && !this.filePath.isEmpty();
    }

    private void createParentDirectories(Path path) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
    }

    public String getFilePath() {
        return this.filePath;
    }

    public String getFileName() {
        return this.fileName;
    }

    public boolean getFileExists() {
        return this.fileExists;
    }

    public boolean getOperationalStatus() {
        return this.lastOperationSuccessful;
    }
}
