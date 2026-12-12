package course.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import course.http.ApiClient;
import course.model.Measurement;
import java.io.IOException;
import java.net.URI;
import java.time.Instant;

public class KrakenSource implements Source {
    private static final URI KRAKEN_URL = URI.create("https://api.kraken.com/0/public/Ticker?pair=XBTUSD");

    private final ApiClient client;
    private final ObjectMapper mapper;

    public KrakenSource(ApiClient client, ObjectMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    public Measurement fetch() throws IOException, InterruptedException {
        String body = client.get(KRAKEN_URL);
        JsonNode ticker = mapper.readTree(body);
        if (!ticker.path("error").isEmpty()) {
            throw new IOException("Kraken returned an error");
        }
        JsonNode trade = ticker.path("result").path("XXBTZUSD").path("c");
        double price = trade.path(0).asDouble();
        if (!Double.isFinite(price) || price <= 0) {
            throw new IOException("Invalid Bitcoin price");
        }
        return new Measurement("crypto", "Bitcoin", price, "USD", Instant.now());
    }
}
