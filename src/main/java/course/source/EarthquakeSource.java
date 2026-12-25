package course.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import course.http.ApiClient;
import course.model.Measurement;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;

public class EarthquakeSource implements Source {
    private static final String EARTHQUAKE_URL = "https://earthquake.usgs.gov/fdsnws/event/1/query";

    private final ApiClient client;
    private final ObjectMapper mapper;

    public EarthquakeSource(ApiClient client, ObjectMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "earthquake";
    }

    @Override
    public void validate(Map<String, String> params) {
        Params.checkNames(params, "minmagnitude");
        Params.checkNumber(params, "minmagnitude", 0, 10);
    }

    @Override
    public Measurement fetch(Map<String, String> params) throws IOException, InterruptedException {
        JsonNode earthquake = readEarthquake(request(params.getOrDefault("minmagnitude", "5")));
        String place = earthquake.path("place").asText();
        double magnitude = earthquake.path("mag").doubleValue();
        return new Measurement(name(), place, magnitude, "magnitude", Instant.now());
    }

    private String request(String minMagnitude) throws IOException, InterruptedException {
        return client.get(EARTHQUAKE_URL, Map.of(
                "format", "geojson",
                "orderby", "time",
                "limit", "1",
                "minmagnitude", minMagnitude));
    }

    private JsonNode readEarthquake(String body) throws IOException {
        JsonNode earthquake = mapper.readTree(body).path("features").path(0).path("properties");
        if (!earthquake.path("mag").isNumber() || earthquake.path("place").asText().isBlank()) {
            throw new IOException("Earthquake data is missing");
        }
        return earthquake;
    }
}
