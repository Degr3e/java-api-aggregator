package course.cli;

import course.model.Measurement;
import course.service.Aggregator;
import java.io.IOException;
import java.util.List;

public class Console {
    private final Aggregator aggregator;

    public Console(Aggregator aggregator) {
        this.aggregator = aggregator;
    }

    public void run(String[] args) throws IOException, InterruptedException {
        if (args.length != 2 || !args[0].equals("fetch")) {
            throw new IllegalArgumentException("Usage: fetch weather,steam,crypto");
        }
        List<String> names = List.of(args[1].split(",", -1));
        for (Measurement result : aggregator.fetch(names)) {
            print(result);
        }
    }

    private void print(Measurement result) {
        System.out.println(result.source() + " | " + result.name() + " | "
                + result.value() + " " + result.unit() + " | " + result.fetchedAt());
    }
}
