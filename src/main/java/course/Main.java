package course;

import com.fasterxml.jackson.databind.ObjectMapper;
import course.cli.Console;
import course.http.ApiClient;
import course.service.Aggregator;
import course.source.KrakenSource;
import course.source.Source;
import course.source.SteamSource;
import course.source.WeatherSource;
import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        try (HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            ApiClient client = new ApiClient(http);
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Source> sources = Map.of(
                    "weather", new WeatherSource(client, mapper),
                    "steam", new SteamSource(client, mapper),
                    "crypto", new KrakenSource(client, mapper)
            );
            Console console = new Console(new Aggregator(sources));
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
}
