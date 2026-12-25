package course;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import course.model.Measurement;
import course.service.DataService;
import course.storage.JsonStorage;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class DataServiceTest {
    @TempDir
    Path directory;

    @Test
    void parallelWritesDoNotLoseRecords() throws Exception {
        DataService service = new DataService(Map.of("json", new JsonStorage(new ObjectMapper().registerModule(new JavaTimeModule()))),
                directory.resolve("results"));
        Measurement record = new Measurement("crypto", "XBTUSD", 1, "USD", Instant.EPOCH);
        ExecutorService pool = Executors.newFixedThreadPool(4);

        for (int i = 0; i < 20; i++) {
            pool.submit(() -> {
                service.save("json", List.of(record), true);
                return null;
            });
        }
        pool.shutdown();

        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(20, service.read("json", null).size());
    }

    @Test
    void readWithoutFileIsEmpty() throws Exception {
        DataService service = new DataService(Map.of("json", new JsonStorage(new ObjectMapper().registerModule(new JavaTimeModule()))),
                directory.resolve("missing"));
        assertEquals(List.of(), service.read("json", null));
    }
}
