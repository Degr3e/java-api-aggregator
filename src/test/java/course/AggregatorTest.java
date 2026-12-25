package course;

import course.model.Measurement;
import course.service.Aggregator;
import course.source.Source;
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
    private final Map<String, String> params = Map.of("pair", "XBTUSD");
    private Aggregator aggregator;

    @BeforeEach
    void setUp() {
        when(weather.name()).thenReturn("weather");
        when(crypto.name()).thenReturn("crypto");
        aggregator = new Aggregator(List.of(weather, crypto));
    }

    @Test
    void asksOnlySelectedSource() throws Exception {
        Measurement price = new Measurement("crypto", "XBTUSD", 150, "USD", Instant.EPOCH);
        when(crypto.fetch(params)).thenReturn(price);
        assertEquals(price, aggregator.fetch("crypto", params));
        verify(weather, never()).fetch(any());
    }

    @Test
    void validatesWithSelectedSource() {
        aggregator.validate("crypto", params);
        verify(crypto).validate(params);
        verify(weather, never()).validate(any());
    }

    @Test
    void unknownSourceIsAnError() {
        assertThrows(IllegalArgumentException.class, () -> aggregator.checkName("bad"));
        assertThrows(IllegalArgumentException.class, () -> aggregator.validate("bad", params));
        assertThrows(IllegalArgumentException.class, () -> aggregator.fetch("bad", params));
    }
}
