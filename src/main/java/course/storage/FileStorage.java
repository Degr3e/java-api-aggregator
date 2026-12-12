package course.storage;

import course.model.Measurement;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public interface FileStorage {
    List<Measurement> read(Path file) throws IOException;

    void write(Path file, List<Measurement> records) throws IOException;

    default void save(Path file, List<Measurement> records, boolean append) throws IOException {
        List<Measurement> all = new ArrayList<>();
        if (append && Files.exists(file)) {
            all.addAll(read(file));
        }
        all.addAll(records);

        Path directory = file.toAbsolutePath().getParent();
        Files.createDirectories(directory);
        Path temp = Files.createTempFile(directory, "results-", ".tmp");
        try {
            write(temp, all);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
