package course.polling;

import java.util.List;

public record PollingStatus(boolean running, List<String> sources, int n, int t) {
}
