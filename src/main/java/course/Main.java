package course;

import com.fasterxml.jackson.databind.ObjectMapper;
import course.http.ApiClient;
import course.model.Measurement;
import course.source.Source;
import course.source.WeatherSource;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

public class Main {
    public static void main(String[] args) {
        try (HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            Source weather = new WeatherSource(new ApiClient(http), new ObjectMapper());
            Measurement result = weather.fetch();
            System.out.println(result.name() + ": " + result.value() + " " + result.unit());
            System.out.println("Checked at " + result.fetchedAt());
        } catch (HttpTimeoutException e) {
            System.err.println("Weather request timed out");
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Could not load weather: " + e.getMessage());
            System.exit(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Request stopped");
            System.exit(1);
        }
    }
}
