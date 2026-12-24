package course;

import course.model.Measurement;
import course.service.Aggregator;
import course.source.Source;
import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AggregatorTest {
    private final Source weather = mock(Source.class);
    private final Source crypto = mock(Source.class);
    private Aggregator aggregator;

    @BeforeEach
    void setUp() {
        when(weather.name()).thenReturn("weather");
        when(crypto.name()).thenReturn("crypto");
        aggregator = new Aggregator(List.of(weather, crypto));
        clearInvocations(weather, crypto);
    }

    @Test
    void checksAllNamesBeforeFirstRequest() {
        assertThrows(IllegalArgumentException.class, () -> aggregator.fetch(List.of("weather", "bad")));
        verifyNoInteractions(weather);
    }

    @Test
    void continuesAfterTimeout() throws Exception {
        Measurement game = new Measurement("crypto", "XBTUSD", 150, "USD", Instant.EPOCH);
        when(weather.fetch(Map.of())).thenThrow(new HttpTimeoutException("Timeout"));
        when(crypto.fetch(Map.of())).thenReturn(game);
        assertEquals(List.of(game), aggregator.fetch(List.of("weather", "crypto")));
    }

    @Test
    void failsIfAllSourcesFail() throws Exception {
        when(weather.fetch(Map.of())).thenThrow(new IOException("Offline"));
        assertThrows(IOException.class, () -> aggregator.fetch(List.of("weather")));
    }

    @Test
    void stopsAfterInterrupt() throws Exception {
        when(weather.fetch(Map.of())).thenThrow(new InterruptedException());
        assertThrows(InterruptedException.class, () -> aggregator.fetch(List.of("weather", "crypto")));
        verifyNoInteractions(crypto);
    }
}
