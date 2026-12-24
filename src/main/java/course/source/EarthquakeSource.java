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
    public void validate(Map<String, String> params) {
        Params.checkNames(params, "minmagnitude");
        Params.checkNumber(params, "minmagnitude", 0, 10);
    }

    @Override
    public Measurement fetch(Map<String, String> params) throws IOException, InterruptedException {
        Map<String, String> query = new LinkedHashMap<>();
        query.put("format", "geojson");
        query.put("orderby", "time");
        query.put("limit", "1");
        query.put("minmagnitude", params.getOrDefault("minmagnitude", "5"));

        String body = client.get(QueryUri.build(EARTHQUAKE_URL, query));
        JsonNode properties = mapper.readTree(body).path("features").path(0).path("properties");
        JsonNode magnitude = properties.path("mag");
        String place = properties.path("place").asText();
        if (!magnitude.isNumber() || place.isBlank()) {
            throw new IOException("Earthquake data is missing");
        }
        return new Measurement(name(), place, magnitude.doubleValue(), "magnitude", Instant.now());
    }
}
