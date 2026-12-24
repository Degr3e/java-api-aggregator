package course.web;

import course.model.Measurement;
import course.polling.PollingService;
import course.polling.PollingStatus;
import course.polling.StartRequest;
import java.io.IOException;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PollingController {
    private final PollingService service;

    public PollingController(PollingService service) {
        this.service = service;
    }

    @PostMapping("/polling/start")
    public PollingStatus start(@RequestBody(required = false) StartRequest request) throws IOException {
        if (request == null) {
            request = new StartRequest(null, null, null, null, null, null);
        }
        return service.start(request);
    }

    @PostMapping("/polling/stop")
    public PollingStatus stop() {
        return service.stop();
    }

    @GetMapping("/polling/status")
    public PollingStatus status() {
        return service.status();
    }

    @GetMapping("/data")
    public List<Measurement> data(@RequestParam(required = false) String source) throws IOException {
        return service.data(source);
    }
}
