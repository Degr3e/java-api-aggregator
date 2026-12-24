package course.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import course.Main;
import course.http.ApiClient;
import course.polling.PollingScheduler;
import course.polling.PollingService;
import course.service.Aggregator;
import course.service.DataService;
import course.source.EarthquakeSource;
import course.source.KrakenSource;
import course.source.Source;
import course.source.WeatherSource;
import course.storage.CsvStorage;
import course.storage.FileStorage;
import course.storage.JsonStorage;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(PollingProperties.class)
public class AppConfig {
    @Bean
    public HttpClient httpClient() {
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    @Bean
    public ApiClient apiClient(HttpClient httpClient) {
        return new ApiClient(httpClient);
    }

    @Bean
    public Aggregator aggregator(ApiClient client) {
        ObjectMapper mapper = Main.createMapper();
        List<Source> sources = List.of(
                new WeatherSource(client, mapper),
                new EarthquakeSource(client, mapper),
                new KrakenSource(client, mapper)
        );
        return new Aggregator(sources);
    }

    @Bean
    public DataService dataService(PollingProperties properties) {
        Map<String, FileStorage> formats = Map.of(
                "json", new JsonStorage(Main.createMapper()),
                "csv", new CsvStorage());
        return new DataService(formats, Path.of(properties.file()));
    }

    @Bean(destroyMethod = "shutdown")
    public ScheduledThreadPoolExecutor pollingPool(PollingProperties properties) {
        ScheduledThreadPoolExecutor pool = new ScheduledThreadPoolExecutor(properties.n());
        pool.setRemoveOnCancelPolicy(true);
        return pool;
    }

    @Bean
    public PollingScheduler pollingScheduler(ScheduledThreadPoolExecutor pollingPool) {
        return new PollingScheduler(pollingPool);
    }

    @Bean(destroyMethod = "stop")
    public PollingService pollingService(Aggregator aggregator, DataService dataService,
                                         PollingScheduler scheduler, PollingProperties properties) {
        return new PollingService(aggregator, dataService, scheduler, properties);
    }
}
