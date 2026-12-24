package course.service;

import course.model.Measurement;
import course.storage.FileStorage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class DataService {
    private final Map<String, FileStorage> storages;
    private final Path file;

    public DataService(Map<String, FileStorage> storages, Path file) {
        this.storages = storages;
        this.file = file;
    }

    public Path path(String format) {
        checkFormat(format);
        return Path.of(file + "." + format);
    }

    public boolean exists(String format) {
        return Files.exists(path(format));
    }

    public void checkFormat(String format) {
        if (!storages.containsKey(format)) {
            throw new IllegalArgumentException("Use json or csv");
        }
    }

    public synchronized void save(String format, List<Measurement> records, boolean append) throws IOException {
        Path target = path(format);
        storages.get(format).save(target, records, append);
    }

    public synchronized List<Measurement> read(String format, String source) throws IOException {
        Path target = path(format);
        if (Files.notExists(target)) {
            throw new IOException("File not found: " + target);
        }
        List<Measurement> records = storages.get(format).read(target);
        if (source == null) {
            return records;
        }
        return records.stream().filter(record -> record.source().equals(source)).toList();
    }
}
