package course.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import course.http.ApiClient;
import course.http.QueryUri;
import course.model.Measurement;
import java.io.IOException;
import java.time.Instant;
import java.util.Iterator;
import java.util.Map;

public class KrakenSource implements Source {
    private static final String KRAKEN_URL = "https://api.kraken.com/0/public/Ticker";

    private final ApiClient client;
    private final ObjectMapper mapper;

    public KrakenSource(ApiClient client, ObjectMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "crypto";
    }

    @Override
    public void validate(Map<String, String> params) {
        Params.checkNames(params, "pair");
        String pair = params.get("pair");
        if (pair != null && !pair.matches("[A-Z]{6,8}")) {
            throw new IllegalArgumentException("pair must look like XBTUSD");
        }
    }

    @Override
    public Measurement fetch(Map<String, String> params) throws IOException, InterruptedException {
        String pair = params.getOrDefault("pair", "XBTUSD");
        String body = client.get(QueryUri.build(KRAKEN_URL, Map.of("pair", pair)));
        JsonNode ticker = mapper.readTree(body);
        if (!ticker.path("error").isEmpty()) {
            throw new IOException("Kraken returned an error");
        }
        Iterator<JsonNode> pairs = ticker.path("result").elements();
        if (!pairs.hasNext()) {
            throw new IOException("Kraken returned no data for " + pair);
        }
        double price = pairs.next().path("c").path(0).asDouble();
        if (!Double.isFinite(price) || price <= 0) {
            throw new IOException("Invalid price for " + pair);
        }
        String currency = pair.substring(Math.max(0, pair.length() - 3));
        return new Measurement(name(), pair, price, currency, Instant.now());
    }
}
