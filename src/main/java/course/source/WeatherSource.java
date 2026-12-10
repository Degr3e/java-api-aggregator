package course.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import course.http.ApiClient;
import course.model.Measurement;
import java.io.IOException;
import java.net.URI;
import java.time.Instant;

public class WeatherSource implements Source {
    private static final URI WEATHER_URL = URI.create(
            "https://api.open-meteo.com/v1/forecast?latitude=59.94&longitude=30.31&current=temperature_2m");

    private final ApiClient client;
    private final ObjectMapper mapper;

    public WeatherSource(ApiClient client, ObjectMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    public Measurement fetch() throws IOException, InterruptedException {
        String body = client.get(WEATHER_URL);
        JsonNode weather = mapper.readTree(body);
        JsonNode temperature = weather.path("current").path("temperature_2m");
        if (!temperature.isNumber()) {
            throw new IOException("Temperature is missing");
        }
        return new Measurement("weather", "Saint Petersburg", temperature.doubleValue(), "°C", Instant.now());
    }
}
