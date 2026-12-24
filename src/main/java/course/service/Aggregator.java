package course.service;

import course.model.Measurement;
import course.source.Source;
import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Aggregator {
    private static final Logger log = LoggerFactory.getLogger(Aggregator.class);
    private final Map<String, Source> sources;

    public Aggregator(Map<String, Source> sources) {
        this.sources = sources;
    }

    public List<Measurement> fetch(List<String> names) throws IOException, InterruptedException {
        for (String name : names) {
            if (!sources.containsKey(name)) {
                throw new IllegalArgumentException("Unknown source: " + name);
            }
        }

        List<Measurement> results = new ArrayList<>();
        for (String name : names) {
            try {
                log.info("Checking {}", name);
                Source source = sources.get(name);
                results.add(source.fetch(Map.of()));
            } catch (HttpTimeoutException e) {
                log.warn("{}: request timed out", name);
            } catch (IOException e) {
                log.warn("{}: {}", name, e.getMessage());
            }
        }
        if (results.isEmpty()) {
            throw new IOException("No data received");
        }
        return results;
    }
}
