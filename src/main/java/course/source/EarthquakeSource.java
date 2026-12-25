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
    public Measurement fetch(Map<String, String> params) throws IOException, InterruptedException {
        JsonNode earthquake = readEarthquake(request(params.getOrDefault("minmagnitude", "5")));
        String place = earthquake.path("place").asText();
        double magnitude = earthquake.path("mag").doubleValue();
        return new Measurement(name(), place, magnitude, "magnitude", Instant.now());
    }

    private String request(String minMagnitude) throws IOException, InterruptedException {
        Map<String, String> query = new LinkedHashMap<>();
        query.put("format", "geojson");
        query.put("orderby", "time");
        query.put("limit", "1");
        query.put("minmagnitude", minMagnitude);
        return client.get(QueryUri.build(EARTHQUAKE_URL, query));
    }

    private JsonNode readEarthquake(String body) throws IOException {
        JsonNode earthquake = mapper.readTree(body).path("features").path(0).path("properties");
        if (!earthquake.path("mag").isNumber() || earthquake.path("place").asText().isBlank()) {
            throw new IOException("Earthquake data is missing");
        }
        return earthquake;
    }
}
