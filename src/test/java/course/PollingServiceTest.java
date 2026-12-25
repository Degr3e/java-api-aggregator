package course;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import course.config.PollingProperties;
import course.model.Measurement;
import course.polling.PollingScheduler;
import course.polling.PollingService;
import course.polling.StartRequest;
import course.service.Aggregator;
import course.service.DataService;
import course.source.Source;
import course.storage.JsonStorage;
import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PollingServiceTest {
    @TempDir
    Path directory;

    private final Source source = mock(Source.class);
    private final PollingScheduler scheduler = mock(PollingScheduler.class);
    private final Measurement record = new Measurement("crypto", "XBTUSD", 1, "USD", Instant.EPOCH);
    private PollingService service;

    @BeforeEach
    void setUp() {
        when(source.name()).thenReturn("crypto");
        DataService data = new DataService(Map.of("json", new JsonStorage(new ObjectMapper().registerModule(new JavaTimeModule()))),
                directory.resolve("results"));
        PollingProperties defaults = new PollingProperties(2, 10, "json", "append", "unused",
                Map.of("crypto", List.of(Map.of("pair", "XBTUSD"), Map.of("pair", "ETHUSD"))));
        service = new PollingService(new Aggregator(List.of(source)), data, scheduler, defaults);
    }

    @AfterEach
    void tearDown() {
        service.stop();
    }

    @Test
    @SuppressWarnings("unchecked")
    void savesResultOfEachTaskAndSkipsFailed() throws Exception {
        when(source.fetch(any()))
                .thenReturn(record)
                .thenThrow(new HttpTimeoutException("timeout"))
                .thenThrow(new IOException("offline"));
        service.start(new StartRequest(null, null, null, null, null, null));
        ArgumentCaptor<List<Runnable>> jobs = ArgumentCaptor.forClass(List.class);
        verify(scheduler).start(jobs.capture(), eq(2), eq(10));
        assertEquals(2, jobs.getValue().size());

        jobs.getValue().get(0).run();
        jobs.getValue().get(1).run();
        jobs.getValue().get(0).run();

        assertEquals(List.of(record), service.data(null));
        assertEquals(List.of(), service.data("crypto").stream().skip(1).toList());
    }

    @Test
    void sameTasksAreMergedOnlyWithPause() throws Exception {
        Map<String, List<Map<String, String>>> same =
                Map.of("crypto", List.of(Map.of("pair", "XBTUSD"), Map.of("pair", "XBTUSD")));

        service.start(new StartRequest(2, 10, null, null, null, same));
        verify(scheduler).start(argThat(jobs -> jobs.size() == 1), eq(2), eq(10));
        service.stop();

        service.start(new StartRequest(2, 0, null, null, null, same));
        verify(scheduler).start(argThat(jobs -> jobs.size() == 2), eq(2), eq(0));
    }

    @Test
    void createModeClearsOldFile() throws Exception {
        Files.writeString(directory.resolve("results.json"), "old");
        service.start(new StartRequest(1, 5, "json", "create", null, null));
        assertEquals(List.of(), service.data(null));
        assertTrue(service.status().running());
    }

    @Test
    void wrongRequestDoesNotStartThreads() {
        List<StartRequest> wrong = List.of(
                new StartRequest(0, null, null, null, null, null),
                new StartRequest(null, -1, null, null, null, null),
                new StartRequest(null, null, "xml", null, null, null),
                new StartRequest(null, null, null, "bad", null, null),
                new StartRequest(null, null, null, null, List.of("bad"), null),
                new StartRequest(null, null, null, null, List.of(), null),
                new StartRequest(null, null, null, null, null, Map.of("weather", List.of(Map.of()))),
                new StartRequest(null, null, null, null, null, Map.of("crypto", List.of())));
        for (StartRequest request : wrong) {
            assertThrows(IllegalArgumentException.class, () -> service.start(request));
        }
        verifyNoInteractions(scheduler);
    }
}
