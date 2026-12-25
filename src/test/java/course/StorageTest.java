package course;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import course.model.Measurement;
import course.storage.CsvStorage;
import course.storage.FileStorage;
import course.storage.JsonStorage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class StorageTest {
    @TempDir
    Path directory;

    private final Measurement first = new Measurement("weather", "City, \"A\"", -1.5, "°C", Instant.EPOCH);
    private final Measurement second = new Measurement("crypto", "Bitcoin", 47000, "USD", Instant.EPOCH);

    @Test
    void savesJson() throws IOException {
        checkStorage(new JsonStorage(new ObjectMapper().registerModule(new JavaTimeModule())), directory.resolve("test.json"));
    }

    @Test
    void savesCsv() throws IOException {
        checkStorage(new CsvStorage(), directory.resolve("test.csv"));
    }

    private void checkStorage(FileStorage storage, Path file) throws IOException {
        storage.save(file, List.of(first), false);
        storage.save(file, List.of(second), true);
        assertEquals(List.of(first, second), storage.read(file));

        storage.save(file, List.of(second), false);
        assertEquals(List.of(second), storage.read(file));

        Files.writeString(file, "broken");
        assertThrows(IOException.class, () -> storage.save(file, List.of(first), true));
        assertEquals("broken", Files.readString(file));
    }
}
