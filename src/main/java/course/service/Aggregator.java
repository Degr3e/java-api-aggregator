package course.service;

import course.model.Measurement;
import course.source.Source;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Aggregator {
    private final Map<String, Source> sources = new HashMap<>();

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

    public Measurement fetch(String name, Map<String, String> params) throws IOException, InterruptedException {
        checkName(name);
        return sources.get(name).fetch(params);
    }
}
