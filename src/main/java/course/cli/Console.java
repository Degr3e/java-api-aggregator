package course.cli;

import course.model.Measurement;
import course.service.Aggregator;
import course.service.DataService;
import java.io.IOException;
import java.util.List;

public class Console {
    private final Aggregator aggregator;
    private final DataService dataService;

    public Console(Aggregator aggregator, DataService dataService) {
        this.aggregator = aggregator;
        this.dataService = dataService;
    }

    public void run(String[] args) throws IOException, InterruptedException {
        if (args.length == 0) {
            System.out.println("fetch <sources> <json|csv> <create|append>");
            System.out.println("read <json|csv> [source]");
            System.out.println("Example: fetch weather,earthquake,crypto json create");
            return;
        }
        switch (args[0]) {
            case "fetch" -> fetch(args);
            case "read" -> read(args);
            default -> throw new IllegalArgumentException("Unknown command: " + args[0]);
        }
    }

    private void fetch(String[] args) throws IOException, InterruptedException {
        if (args.length != 4) {
            throw new IllegalArgumentException("Usage: fetch weather,earthquake,crypto json create");
        }
        List<String> names = List.of(args[1].split(",", -1));
        String format = args[2];
        dataService.checkFormat(format);
        String mode = args[3];
        if (!mode.equals("create") && !mode.equals("append")) {
            throw new IllegalArgumentException("Use create or append");
        }

        List<Measurement> results = aggregator.fetch(names);
        dataService.save(format, results, mode.equals("append"));
        for (Measurement result : results) {
            print(result);
        }
        System.out.println("Saved to " + dataService.path(format));
    }

    private void read(String[] args) throws IOException {
        if (args.length < 2 || args.length > 3) {
            throw new IllegalArgumentException("Usage: read json [source]");
        }
        String source = args.length == 3 ? args[2] : null;
        if (source != null) {
            aggregator.checkName(source);
        }
        List<Measurement> records = dataService.read(args[1], source);
        if (records.isEmpty()) {
            System.out.println("No records found");
        }
        for (Measurement record : records) {
            print(record);
        }
    }

    private void print(Measurement result) {
        System.out.println(result.source() + " | " + result.name() + " | "
                + result.value() + " " + result.unit() + " | " + result.fetchedAt());
    }
}
