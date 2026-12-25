package course.polling;

import course.config.PollingProperties;
import course.model.Measurement;
import course.service.Aggregator;
import course.service.DataService;
import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PollingService {
    private static final Logger log = LoggerFactory.getLogger("polling");

    private final Aggregator aggregator;
    private final DataService dataService;
    private final PollingScheduler scheduler;
    private final PollingProperties defaults;

    private PollingStatus status;
    private String format;

    public PollingService(Aggregator aggregator, DataService dataService, PollingScheduler scheduler,
                          PollingProperties defaults) {
        this.aggregator = aggregator;
        this.dataService = dataService;
        this.scheduler = scheduler;
        this.defaults = defaults;
        this.format = defaults.format();
        this.status = stoppedStatus();
    }

    public synchronized PollingStatus start(StartRequest request) throws IOException {
        if (status.running()) {
            throw new IllegalStateException("Polling is already running");
        }
        int n = request.n() != null ? request.n() : defaults.n();
        int t = request.t() != null ? request.t() : defaults.t();
        String newFormat = request.format() != null ? request.format() : defaults.format();
        String mode = request.mode() != null ? request.mode() : defaults.mode();
        if (n < 1 || t < 0) {
            throw new IllegalArgumentException("n must be at least 1 and t must be at least 0");
        }
        if (!mode.equals("create") && !mode.equals("append")) {
            throw new IllegalArgumentException("Use create or append");
        }
        dataService.checkFormat(newFormat);
        List<PollingTask> tasks = createTasks(request, t);

        if (mode.equals("create")) {
            dataService.save(newFormat, List.of(), false);
        }
        format = newFormat;
        List<Runnable> jobs = new ArrayList<>();
        for (PollingTask task : tasks) {
            jobs.add(() -> poll(task, newFormat));
        }
        scheduler.start(jobs, n, t);
        status = new PollingStatus(true, tasks.stream().map(PollingTask::source).distinct().toList(), n, t);
        return status;
    }

    public synchronized PollingStatus stop() {
        scheduler.stop();
        status = stoppedStatus();
        return status;
    }

    public synchronized PollingStatus status() {
        return status;
    }

    public synchronized List<Measurement> data(String source) throws IOException {
        if (source != null) {
            aggregator.checkName(source);
        }
        return dataService.read(format, source);
    }

    private void poll(PollingTask task, String fileFormat) {
        log.info("[START] {}", task);
        String result = "ERROR";
        try {
            Measurement measurement = aggregator.fetch(task.source(), task.params());
            dataService.save(fileFormat, List.of(measurement), true);
            result = "OK";
        } catch (HttpTimeoutException e) {
            result = "TIMEOUT";
        } catch (IOException | IllegalArgumentException e) {
            result = "ERROR " + e.getMessage();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            result = "INTERRUPTED";
        } finally {
            log.info("[END] {} {}", task, result);
        }
    }

    private List<PollingTask> createTasks(StartRequest request, int t) {
        List<String> names = request.sources() != null
                ? request.sources()
                : List.copyOf(defaults.sources().keySet());
        Map<String, List<Map<String, String>>> custom = request.params() != null ? request.params() : Map.of();
        if (names.isEmpty()) {
            throw new IllegalArgumentException("No sources selected");
        }
        for (String name : custom.keySet()) {
            if (!names.contains(name)) {
                throw new IllegalArgumentException("Parameters for a source that is not selected: " + name);
            }
        }
        List<PollingTask> tasks = new ArrayList<>();
        for (String name : names) {
            aggregator.checkName(name);
            List<Map<String, String>> sets = custom.containsKey(name) ? custom.get(name) : defaults.sources().get(name);
            if (sets == null || sets.isEmpty()) {
                throw new IllegalArgumentException("No parameters for source: " + name);
            }
            for (Map<String, String> set : sets) {
                if (set == null) {
                    throw new IllegalArgumentException("Empty parameter set for source: " + name);
                }
                aggregator.validate(name, set);
                tasks.add(new PollingTask(name, set));
            }
        }
        if (t == 0) {
            return tasks;
        }
        return tasks.stream().distinct().toList();
    }

    private PollingStatus stoppedStatus() {
        return new PollingStatus(false, List.of(), defaults.n(), defaults.t());
    }
}
