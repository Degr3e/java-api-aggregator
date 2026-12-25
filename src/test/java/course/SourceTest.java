package course;

import com.fasterxml.jackson.databind.ObjectMapper;
import course.http.ApiClient;
import course.model.Measurement;
import course.source.EarthquakeSource;
import course.source.KrakenSource;
import course.source.WeatherSource;
import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SourceTest {
    private final ApiClient client = mock(ApiClient.class);
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void zeroIsAValidTemperature() throws Exception {
        when(client.get(any(), any())).thenReturn("""
                {"current":{"temperature_2m":0}}
                """);
        Measurement result = new WeatherSource(client, mapper).fetch(Map.of());
        assertEquals(0, result.value());
        assertEquals("°C", result.unit());
    }

    @Test
    void missingTemperatureIsAnError() throws Exception {
        when(client.get(any(), any())).thenReturn("{}");
        WeatherSource weather = new WeatherSource(client, mapper);
        assertThrows(IOException.class, () -> weather.fetch(Map.of()));
    }

    @Test
    void readsLastEarthquake() throws Exception {
        when(client.get(any(), any())).thenReturn("""
                {"features":[{"properties":{"mag":5.4,"place":"Japan"}}]}
                """);
        Measurement result = new EarthquakeSource(client, mapper).fetch(Map.of("minmagnitude", "5"));
        assertEquals("Japan", result.name());
        assertEquals(5.4, result.value());
    }

    @Test
    void emptyEarthquakeListIsAnError() throws Exception {
        when(client.get(any(), any())).thenReturn("{\"features\":[]}");
        EarthquakeSource source = new EarthquakeSource(client, mapper);
        assertThrows(IOException.class, () -> source.fetch(Map.of()));
    }

    @Test
    void readsLastTradePrice() throws Exception {
        when(client.get(any(), any())).thenReturn("""
                {"error":[],"result":{"XXBTZUSD":{"c":["47500.25","0.001"]}}}
                """);
        Measurement result = new KrakenSource(client, mapper).fetch(Map.of());
        assertEquals(47500.25, result.value());
        assertEquals("USD", result.unit());
    }

    @Test
    void readsOtherPair() throws Exception {
        when(client.get(any(), any())).thenReturn("""
                {"error":[],"result":{"XETHZEUR":{"c":["1500.5","1"]}}}
                """);
        Measurement result = new KrakenSource(client, mapper).fetch(Map.of("pair", "ETHEUR"));
        assertEquals(1500.5, result.value());
        assertEquals("EUR", result.unit());
    }
}
