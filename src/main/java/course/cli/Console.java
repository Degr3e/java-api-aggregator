package course.cli;

import course.model.Measurement;
import course.service.Aggregator;
import course.storage.FileStorage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class Console {
    private final Aggregator aggregator;
    private final Map<String, FileStorage> formats;

    public Console(Aggregator aggregator, Map<String, FileStorage> formats) {
        this.aggregator = aggregator;
        this.formats = formats;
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
        FileStorage storage = getStorage(args[2]);
        Path file = Path.of("data", "results." + args[2]);
        String mode = args[3];
        if (!mode.equals("create") && !mode.equals("append")) {
            throw new IllegalArgumentException("Use create or append");
        }

        List<Measurement> results = aggregator.fetch(names);
        storage.save(file, results, mode.equals("append"));
        for (Measurement result : results) {
            print(result);
        }
        System.out.println("Saved to " + file);
    }

    private void read(String[] args) throws IOException {
        if (args.length < 2 || args.length > 3) {
            throw new IllegalArgumentException("Usage: read json [source]");
        }
        FileStorage storage = getStorage(args[1]);
        Path file = Path.of("data", "results." + args[1]);
        if (Files.notExists(file)) {
            throw new IOException("File not found: " + file);
        }

        int count = 0;
        for (Measurement result : storage.read(file)) {
            if (args.length == 2 || result.source().equals(args[2])) {
                print(result);
                count++;
            }
        }
        if (count == 0) {
            System.out.println("No records found");
        }
    }

    private FileStorage getStorage(String format) {
        if (!formats.containsKey(format)) {
            throw new IllegalArgumentException("Use json or csv");
        }
        return formats.get(format);
    }

    private void print(Measurement result) {
        System.out.println(result.source() + " | " + result.name() + " | "
                + result.value() + " " + result.unit() + " | " + result.fetchedAt());
    }
}
