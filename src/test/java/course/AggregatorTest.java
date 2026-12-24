package course;

import course.model.Measurement;
import course.service.Aggregator;
import course.source.Source;
import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AggregatorTest {
    private final Source weather = mock(Source.class);
    private final Source steam = mock(Source.class);
    private final Aggregator aggregator = new Aggregator(Map.of("weather", weather, "steam", steam));

    @Test
    void checksAllNamesBeforeFirstRequest() {
        assertThrows(IllegalArgumentException.class, () -> aggregator.fetch(List.of("weather", "bad")));
        verifyNoInteractions(weather);
    }

    @Test
    void continuesAfterTimeout() throws Exception {
        Measurement game = new Measurement("steam", "Dota 2", 150, "players", Instant.EPOCH);
        when(weather.fetch(Map.of())).thenThrow(new HttpTimeoutException("Timeout"));
        when(steam.fetch(Map.of())).thenReturn(game);
        assertEquals(List.of(game), aggregator.fetch(List.of("weather", "steam")));
    }

    @Test
    void failsIfAllSourcesFail() throws Exception {
        when(weather.fetch(Map.of())).thenThrow(new IOException("Offline"));
        assertThrows(IOException.class, () -> aggregator.fetch(List.of("weather")));
    }

    @Test
    void stopsAfterInterrupt() throws Exception {
        when(weather.fetch(Map.of())).thenThrow(new InterruptedException());
        assertThrows(InterruptedException.class, () -> aggregator.fetch(List.of("weather", "steam")));
        verifyNoInteractions(steam);
    }
}
