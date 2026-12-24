package course;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import course.cli.Console;
import course.http.ApiClient;
import course.service.Aggregator;
import course.service.DataService;
import course.source.EarthquakeSource;
import course.source.KrakenSource;
import course.source.Source;
import course.source.WeatherSource;
import course.storage.CsvStorage;
import course.storage.FileStorage;
import course.storage.JsonStorage;
import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        try (HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            ApiClient client = new ApiClient(http);
            ObjectMapper mapper = createMapper();
            List<Source> sources = List.of(
                    new WeatherSource(client, mapper),
                    new EarthquakeSource(client, mapper),
                    new KrakenSource(client, mapper)
            );
            Map<String, FileStorage> formats = Map.of("json", new JsonStorage(mapper), "csv", new CsvStorage());
            DataService dataService = new DataService(formats, Path.of("data", "results"));
            Console console = new Console(new Aggregator(sources), dataService);
            console.run(args);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(2);
        } catch (IOException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Request stopped");
            System.exit(1);
        }
    }

    static ObjectMapper createMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES);
        mapper.enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES);
        mapper.enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
        return mapper;
    }
}
