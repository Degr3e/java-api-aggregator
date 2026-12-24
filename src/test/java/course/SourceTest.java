package course;

import com.fasterxml.jackson.databind.ObjectMapper;
import course.http.ApiClient;
import course.model.Measurement;
import course.source.KrakenSource;
import course.source.SteamSource;
import course.source.WeatherSource;
import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SourceTest {
    private final ApiClient client = mock(ApiClient.class);
    private final ObjectMapper mapper = Main.createMapper();

    @Test
    void zeroIsAValidTemperature() throws Exception {
        when(client.get(any())).thenReturn("""
                {"current":{"temperature_2m":0}}
                """);
        Measurement result = new WeatherSource(client, mapper).fetch(Map.of());
        assertEquals(0, result.value());
        assertEquals("°C", result.unit());
    }

    @Test
    void missingTemperatureIsAnError() throws Exception {
        when(client.get(any())).thenReturn("{}");
        WeatherSource weather = new WeatherSource(client, mapper);
        assertThrows(IOException.class, () -> weather.fetch(Map.of()));
    }

    @Test
    void findsDotaByIdAndReadsCurrentPlayers() throws Exception {
        when(client.get(any())).thenReturn("""
                {"response":{"ranks":[
                    {"appid":730,"concurrent_in_game":500},
                    {"appid":570,"concurrent_in_game":300,"peak_in_game":400}
                ]}}
                """);
        Measurement result = new SteamSource(client, mapper).fetch(Map.of());
        assertEquals("Dota 2", result.name());
        assertEquals(300, result.value());
    }

    @Test
    void readsLastTradePrice() throws Exception {
        when(client.get(any())).thenReturn("""
                {"error":[],"result":{"XXBTZUSD":{"c":["47500.25","0.001"]}}}
                """);
        Measurement result = new KrakenSource(client, mapper).fetch(Map.of());
        assertEquals(47500.25, result.value());
        assertEquals("USD", result.unit());
    }
}
