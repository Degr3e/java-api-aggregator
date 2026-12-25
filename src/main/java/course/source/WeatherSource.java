package course.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import course.http.ApiClient;
import course.http.QueryUri;
import course.model.Measurement;
import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

public class WeatherSource implements Source {
    private static final String WEATHER_URL = "https://api.open-meteo.com/v1/forecast";

    private final ApiClient client;
    private final ObjectMapper mapper;

    public WeatherSource(ApiClient client, ObjectMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "weather";
    }

    @Override
    public Measurement fetch(Map<String, String> params) throws IOException, InterruptedException {
        String latitude = params.getOrDefault("latitude", "59.94");
        String longitude = params.getOrDefault("longitude", "30.31");
        double temperature = readTemperature(request(latitude, longitude));
        return new Measurement(name(), latitude + "," + longitude, temperature, "°C", Instant.now());
    }

    private String request(String latitude, String longitude) throws IOException, InterruptedException {
        Map<String, String> query = new LinkedHashMap<>();
        query.put("latitude", latitude);
        query.put("longitude", longitude);
        query.put("current", "temperature_2m");
        return client.get(QueryUri.build(WEATHER_URL, query));
    }

    private double readTemperature(String body) throws IOException {
        JsonNode temperature = mapper.readTree(body).path("current").path("temperature_2m");
        if (!temperature.isNumber()) {
            throw new IOException("Temperature is missing");
        }
        return temperature.doubleValue();
    }
}
