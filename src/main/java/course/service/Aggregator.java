package course.service;

import course.model.Measurement;
import course.source.Source;
import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Aggregator {
    private static final Logger log = LoggerFactory.getLogger(Aggregator.class);
    private final Map<String, Source> sources = new LinkedHashMap<>();

    public Aggregator(List<Source> sources) {
        for (Source source : sources) {
            this.sources.put(source.name(), source);
        }
    }

    public void checkName(String name) {
        if (!sources.containsKey(name)) {
            throw new IllegalArgumentException("Unknown source: " + name);
        }
    }

    public void validate(String name, Map<String, String> params) {
        checkName(name);
        sources.get(name).validate(params);
    }

    public Measurement fetchOne(String name, Map<String, String> params) throws IOException, InterruptedException {
        checkName(name);
        return sources.get(name).fetch(params);
    }

    public List<Measurement> fetch(List<String> names) throws IOException, InterruptedException {
        for (String name : names) {
            checkName(name);
        }

        List<Measurement> results = new ArrayList<>();
        for (String name : names.stream().distinct().toList()) {
            try {
                log.info("Checking {}", name);
                results.add(sources.get(name).fetch(Map.of()));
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
